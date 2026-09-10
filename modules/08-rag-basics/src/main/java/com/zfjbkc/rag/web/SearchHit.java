package com.zfjbkc.rag.web;

import java.util.List;
import java.util.Map;

/**
 * 单条检索命中。
 *
 * @param content  片段文本
 * @param score    相似度（SimpleVectorStore 余弦相似度）
 * @param metadata 元数据（source / chunkIndex 等）
 */
public record SearchHit(String content, Double score, Map<String, Object> metadata) {
}
