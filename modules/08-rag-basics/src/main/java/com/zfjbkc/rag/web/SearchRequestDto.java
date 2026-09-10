package com.zfjbkc.rag.web;

/**
 * 检索请求。
 *
 * @param query 用户查询
 * @param topK  可选，覆盖默认 TopK
 */
public record SearchRequestDto(String query, Integer topK) {
}
