package com.zfjbkc.springai.web;

/**
 * 聊天请求体。
 *
 * @param message 用户问题
 */
public record ChatRequest(String message) {
}
