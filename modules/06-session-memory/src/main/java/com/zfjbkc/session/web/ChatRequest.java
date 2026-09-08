package com.zfjbkc.session.web;

/**
 * 带会话标识的聊天请求体。
 *
 * @param sessionId 会话 ID，同一会话多轮可引用上下文
 * @param message   用户问题
 */
public record ChatRequest(String sessionId, String message) {
}
