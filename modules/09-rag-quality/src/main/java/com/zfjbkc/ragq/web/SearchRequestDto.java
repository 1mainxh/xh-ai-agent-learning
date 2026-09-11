package com.zfjbkc.ragq.web;

/**
 * @param query 查询
 * @param topK  可选
 * @param mode  naive|hybrid|hybrid_rerank
 */
public record SearchRequestDto(String query, Integer topK, String mode) {
}
