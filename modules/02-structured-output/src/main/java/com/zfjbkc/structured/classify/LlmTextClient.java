package com.zfjbkc.structured.classify;

import com.zfjbkc.hello.model.ChatMessage;

import java.util.List;

/**
 * 文本补全客户端抽象。
 *
 * <p>隔离「分类编排」与「具体 HTTP/SDK」，便于单测用假实现替换真实模型调用。
 */
@FunctionalInterface
public interface LlmTextClient {

    /**
     * 发起一次同步文本补全。
     *
     * @param messages    对话消息（含 system / few-shot / user）
     * @param temperature 采样温度；结构化任务通常取偏低值
     * @param maxTokens   生成上限，防止输出过长拖垮解析
     * @return 模型原始文本内容（可能含 Markdown 或解释）
     */
    String complete(List<ChatMessage> messages, double temperature, int maxTokens);
}
