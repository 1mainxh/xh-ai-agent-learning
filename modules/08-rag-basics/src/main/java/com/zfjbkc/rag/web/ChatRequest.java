package com.zfjbkc.rag.web;

/**
 * RAG 问答请求。
 *
 * @param message 用户问题
 */
public record ChatRequest(String message) {
}
