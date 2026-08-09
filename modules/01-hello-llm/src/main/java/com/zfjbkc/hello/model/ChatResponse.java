package com.zfjbkc.hello.model;

public record ChatResponse(String content, String finishReason, TokenUsage usage) {
}
