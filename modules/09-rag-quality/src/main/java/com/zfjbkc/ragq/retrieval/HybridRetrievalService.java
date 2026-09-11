package com.zfjbkc.ragq.retrieval;

import com.zfjbkc.ragq.config.RagQualityProperties;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 三模式检索：naive / hybrid(RRF) / hybrid_rerank。
 */
@Service
public class HybridRetrievalService {

    private final VectorStore vectorStore;
    private final KeywordIndex keywordIndex;
    private final LocalReranker localReranker;
    private final RagQualityProperties properties;

    public HybridRetrievalService(VectorStore vectorStore,
                                  KeywordIndex keywordIndex,
                                  LocalReranker localReranker,
                                  RagQualityProperties properties) {
        this.vectorStore = vectorStore;
        this.keywordIndex = keywordIndex;
        this.localReranker = localReranker;
        this.properties = properties;
    }

    /**
     * @param query 查询
     * @param topK  输出条数
     * @param mode  模式
     * @return 命中列表
     */
    public List<ScoredHit> search(String query, int topK, SearchMode mode) {
        int k = topK > 0 ? topK : properties.getTopK();
        return switch (mode) {
            case naive -> naiveSearch(query, k);
            case hybrid -> hybridSearch(query, k, false);
            case hybrid_rerank -> hybridSearch(query, k, true);
        };
    }

    private List<ScoredHit> naiveSearch(String query, int topK) {
        List<Document> docs = vectorStore.similaritySearch(SearchRequest.builder()
                .query(query)
                .topK(topK)
                .similarityThreshold(properties.getSimilarityThreshold())
                .build());
        List<ScoredHit> hits = new ArrayList<>();
        for (Document doc : docs) {
            hits.add(toHit(doc, doc.getScore(), null, null, null,
                    doc.getScore() == null ? 0.0 : doc.getScore()));
        }
        return hits;
    }

    private List<ScoredHit> hybridSearch(String query, int topK, boolean withRerank) {
        int vectorN = properties.getHybrid().getVectorTopN();
        int keywordN = properties.getHybrid().getKeywordTopN();
        int rrfK = properties.getHybrid().getRrfK();

        int poolSize = withRerank
                ? Math.max(topK * Math.max(1, properties.getRerank().getCandidateMultiplier()), topK)
                : topK;

        List<Document> vectorDocs = vectorStore.similaritySearch(SearchRequest.builder()
                .query(query)
                .topK(vectorN)
                .similarityThreshold(properties.getSimilarityThreshold())
                .build());
        List<Map.Entry<String, Double>> keywordHits = keywordIndex.search(query, keywordN);

        Map<String, Integer> vectorRank = new LinkedHashMap<>();
        Map<String, Double> vectorScores = new HashMap<>();
        Map<String, Document> docsById = new HashMap<>();
        for (int i = 0; i < vectorDocs.size(); i++) {
            Document doc = vectorDocs.get(i);
            vectorRank.put(doc.getId(), i + 1);
            vectorScores.put(doc.getId(), doc.getScore() == null ? 0.0 : doc.getScore());
            docsById.put(doc.getId(), doc);
        }

        Map<String, Integer> keywordRank = new LinkedHashMap<>();
        Map<String, Double> keywordScores = new HashMap<>();
        for (int i = 0; i < keywordHits.size(); i++) {
            Map.Entry<String, Double> e = keywordHits.get(i);
            keywordRank.put(e.getKey(), i + 1);
            keywordScores.put(e.getKey(), e.getValue());
            if (!docsById.containsKey(e.getKey())) {
                KeywordIndex.IndexedChunk chunk = keywordIndex.get(e.getKey());
                if (chunk != null) {
                    docsById.put(e.getKey(), Document.builder()
                            .id(chunk.id())
                            .text(chunk.text())
                            .metadata(chunk.metadata())
                            .build());
                }
            }
        }

        Map<String, Double> fused = new HashMap<>();
        for (String id : docsById.keySet()) {
            double score = 0;
            if (vectorRank.containsKey(id)) {
                score += 1.0 / (rrfK + vectorRank.get(id));
            }
            if (keywordRank.containsKey(id)) {
                score += 1.0 / (rrfK + keywordRank.get(id));
            }
            fused.put(id, score);
        }

        List<ScoredHit> fusedHits = new ArrayList<>();
        for (Map.Entry<String, Double> e : fused.entrySet()) {
            Document doc = docsById.get(e.getKey());
            if (doc == null) {
                continue;
            }
            fusedHits.add(toHit(
                    doc,
                    vectorScores.get(e.getKey()),
                    keywordScores.get(e.getKey()),
                    e.getValue(),
                    null,
                    e.getValue()
            ));
        }
        fusedHits.sort(Comparator.comparingDouble(ScoredHit::finalScore).reversed());
        if (fusedHits.size() > poolSize) {
            fusedHits = new ArrayList<>(fusedHits.subList(0, poolSize));
        }

        if (!withRerank) {
            if (fusedHits.size() > topK) {
                return List.copyOf(fusedHits.subList(0, topK));
            }
            return List.copyOf(fusedHits);
        }

        return localReranker.rerank(
                query,
                fusedHits,
                properties.getRerank().getAlpha(),
                properties.getRerank().getBeta(),
                topK
        );
    }

    private static ScoredHit toHit(Document doc,
                                   Double vectorScore,
                                   Double keywordScore,
                                   Double fusedScore,
                                   Double rerankScore,
                                   double finalScore) {
        Map<String, Object> meta = doc.getMetadata() == null
                ? Map.of()
                : new HashMap<>(doc.getMetadata());
        String source = meta.get("source") == null ? "" : String.valueOf(meta.get("source"));
        return new ScoredHit(
                doc.getId(),
                doc.getText(),
                source,
                meta,
                vectorScore,
                keywordScore,
                fusedScore,
                rerankScore,
                finalScore
        );
    }
}
