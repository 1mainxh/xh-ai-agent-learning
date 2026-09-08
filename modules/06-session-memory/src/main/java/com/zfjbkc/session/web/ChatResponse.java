package com.zfjbkc.session.web;

/**
 * 带会话标识的聊天响应体。
 *
 * @param sessionId 回写请求中的会话 ID
 * @param answer    模型最终回答（可能已经过工具调用）
 */
public record ChatResponse(String sessionId, String answer) {
}
