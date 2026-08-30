package com.zfjbkc.springai.web;

/**
 * 聊天响应体。
 *
 * @param answer 模型最终回答（可能已经过工具调用）
 */
public record ChatResponse(String answer) {
}
