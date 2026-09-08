package com.zfjbkc.obs.web;

/**
 * 聊天响应体；成功与降级均使用此结构。
 *
 * @param sessionId 回写请求中的会话 ID
 * @param traceId   本次请求追踪 ID，与 {@code X-Trace-Id} 一致
 * @param answer    模型回答或面向用户的降级/校验说明（不含堆栈）
 */
public record ChatResponse(String sessionId, String traceId, String answer) {
}
