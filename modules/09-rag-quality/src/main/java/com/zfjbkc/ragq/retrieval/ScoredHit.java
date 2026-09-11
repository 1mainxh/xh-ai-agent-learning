package com.zfjbkc.ragq.retrieval;

import java.util.Map;

/**
 * 单条检索命中（含多路分数，便于对比与评测）。
 *
 * @param id            chunk id
 * @param content       文本
 * @param source        相对 doc 路径
 * @param metadata      元数据
 * @param vectorScore   向量相似度（可空）
 * @param keywordScore  关键词粗分（可空）
 * @param fusedScore    RRF 分（可空）
 * @param rerankScore   重排分（可空）
 * @param finalScore    用于排序/拒答的最终分
 */
public record ScoredHit(
        String id,
        String content,
        String source,
        Map<String, Object> metadata,
        Double vectorScore,
        Double keywordScore,
        Double fusedScore,
        Double rerankScore,
        double finalScore
) {
}
