package com.zfjbkc.ragq.web;

/**
 * @param message 用户问题
 * @param mode    检索模式
 * @param topK    可选
 */
public record ChatRequest(String message, String mode, Integer topK) {
}
