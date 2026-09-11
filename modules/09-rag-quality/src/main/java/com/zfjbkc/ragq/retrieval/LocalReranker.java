package com.zfjbkc.ragq.retrieval;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 教学本地 Rerank：{@code α * vectorScore + β * keywordOverlap}。
 */
@Component
public class LocalReranker {

    private final KeywordIndex keywordIndex;

    public LocalReranker(KeywordIndex keywordIndex) {
        this.keywordIndex = keywordIndex;
    }

    /**
     * @param query   查询
     * @param candidates 候选（需含 vectorScore 或 fusedScore 作为向量侧输入）
     * @param alpha   向量权重
     * @param beta    关键词重叠权重
     * @param topK    输出条数
     * @return 重排后 TopK
     */
    public List<ScoredHit> rerank(String query,
                                  List<ScoredHit> candidates,
                                  double alpha,
                                  double beta,
                                  int topK) {
        List<ScoredHit> rescored = new ArrayList<>(candidates.size());
        for (ScoredHit hit : candidates) {
            double vectorSide = hit.vectorScore() != null
                    ? hit.vectorScore()
                    : (hit.fusedScore() != null ? normalizeFused(hit.fusedScore()) : 0.0);
            double overlap = keywordIndex.overlapRatio(query, hit.id());
            double rerankScore = alpha * vectorSide + beta * overlap;
            rescored.add(new ScoredHit(
                    hit.id(),
                    hit.content(),
                    hit.source(),
                    hit.metadata(),
                    hit.vectorScore(),
                    hit.keywordScore() != null ? hit.keywordScore() : overlap,
                    hit.fusedScore(),
                    rerankScore,
                    rerankScore
            ));
        }
        rescored.sort(Comparator.comparingDouble(ScoredHit::finalScore).reversed());
        if (rescored.size() > topK) {
            return List.copyOf(rescored.subList(0, topK));
        }
        return List.copyOf(rescored);
    }

    /** RRF 分通常很小，压到大致 [0,1] 便于与 overlap 加权。 */
    private static double normalizeFused(double fused) {
        return Math.min(1.0, fused * 10.0);
    }
}
