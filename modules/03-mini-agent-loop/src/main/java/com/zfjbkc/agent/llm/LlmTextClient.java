package com.zfjbkc.agent.llm;

import com.zfjbkc.hello.model.ChatMessage;

import java.util.List;

/**
 * 文本补全抽象，便于单测用假实现替换真实模型。
 */
@FunctionalInterface
public interface LlmTextClient {

    /**
     * @param messages    对话上下文
     * @param temperature 采样温度
     * @param maxTokens   生成上限
     * @return 模型原始文本
     */
    String complete(List<ChatMessage> messages, double temperature, int maxTokens);
}
