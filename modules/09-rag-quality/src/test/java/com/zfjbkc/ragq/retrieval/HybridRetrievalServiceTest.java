package com.zfjbkc.ragq.retrieval;

import com.zfjbkc.ragq.config.RagQualityProperties;
import com.zfjbkc.ragq.embedding.HashEmbeddingModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SimpleVectorStore;

import java.util.HashSet;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HybridRetrievalServiceTest {

    private HybridRetrievalService service;
    private KeywordIndex keywordIndex;

    @BeforeEach
    void setUp() {
        HashEmbeddingModel embedding = new HashEmbeddingModel(32);
        SimpleVectorStore store = SimpleVectorStore.builder(embedding).build();
        keywordIndex = new KeywordIndex();
        LocalReranker reranker = new LocalReranker(keywordIndex);
        RagQualityProperties props = new RagQualityProperties();
        props.setTopK(3);
        props.setSimilarityThreshold(0.0);
        props.getHybrid().setVectorTopN(5);
        props.getHybrid().setKeywordTopN(5);
        props.getRerank().setAlpha(0.5);
        props.getRerank().setBeta(0.5);

        Document d1 = Document.builder()
                .id("w08.md#0")
                .text("Week8 使用 SimpleVectorStore 做本地向量检索与落盘")
                .metadata(Map.of("source", "notes/w08-rag-basics.md"))
                .build();
        Document d2 = Document.builder()
                .id("w07.md#0")
                .text("Week7 TraceIdFilter 与教学熔断 SimpleCircuitBreaker")
                .metadata(Map.of("source", "notes/w07-observability-drill.md"))
                .build();
        store.add(List.of(d1, d2));
        keywordIndex.rebuild(List.of(
                indexed(d1),
                indexed(d2)
        ));
        service = new HybridRetrievalService(store, keywordIndex, reranker, props);
    }

    @Test
    void naiveAndHybridReturnHits() {
        List<ScoredHit> naive = service.search("SimpleVectorStore", 2, SearchMode.naive);
        List<ScoredHit> hybrid = service.search("SimpleVectorStore", 2, SearchMode.hybrid);
        List<ScoredHit> rerank = service.search("SimpleVectorStore 落盘", 2, SearchMode.hybrid_rerank);
        assertFalse(naive.isEmpty());
        assertFalse(hybrid.isEmpty());
        assertFalse(rerank.isEmpty());
        assertTrue(rerank.get(0).rerankScore() != null || rerank.get(0).finalScore() > 0);
        assertEquals("notes/w08-rag-basics.md", rerank.get(0).source());
    }

    private static KeywordIndex.IndexedChunk indexed(Document doc) {
        return new KeywordIndex.IndexedChunk(
                doc.getId(),
                doc.getText(),
                String.valueOf(doc.getMetadata().get("source")),
                doc.getMetadata(),
                new HashSet<>(SimpleTokenizer.tokenize(doc.getText()))
        );
    }
}
