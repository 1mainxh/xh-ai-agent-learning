package com.zfjbkc.rag.web;

import java.util.List;

/**
 * 检索响应。
 *
 * @param query 原查询
 * @param hits  TopK 命中
 */
public record SearchResponse(String query, List<SearchHit> hits) {
}
