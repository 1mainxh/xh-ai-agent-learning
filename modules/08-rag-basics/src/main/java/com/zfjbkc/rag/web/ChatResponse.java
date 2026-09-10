package com.zfjbkc.rag.web;

import java.util.List;

/**
 * RAG 问答响应。
 *
 * @param answer    模型回答
 * @param citations 检索引用（source + score）
 */
public record ChatResponse(String answer, List<Citation> citations) {

    /**
     * 引用条目。
     *
     * @param source 相对 doc 路径
     * @param score  相似度
     */
    public record Citation(String source, Double score) {
    }
}
