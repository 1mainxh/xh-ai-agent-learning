package com.zfjbkc.ragq.web;

import com.zfjbkc.ragq.retrieval.ScoredHit;

import java.util.List;

/**
 * @param query 原查询
 * @param mode  模式
 * @param hits  命中
 */
public record SearchResponse(String query, String mode, List<ScoredHit> hits) {
}
