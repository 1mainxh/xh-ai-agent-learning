package com.zfjbkc.ragq.retrieval;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 进程内倒排索引：入库时写入，支持关键词 TopN 检索。
 */
@Component
public class KeywordIndex {

    /**
     * 索引中的 chunk。
     *
     * @param id       chunk id
     * @param text     原文
     * @param source   来源路径
     * @param metadata 元数据副本
     * @param tokens   分词结果
     */
    public record IndexedChunk(
            String id,
            String text,
            String source,
            Map<String, Object> metadata,
            Set<String> tokens
    ) {
    }

    private final Map<String, IndexedChunk> byId = new ConcurrentHashMap<>();
    private final Map<String, Set<String>> inverted = new ConcurrentHashMap<>();

    /**
     * 清空并重建。
     *
     * @param chunks 全量 chunk
     */
    public synchronized void rebuild(List<IndexedChunk> chunks) {
        byId.clear();
        inverted.clear();
        for (IndexedChunk chunk : chunks) {
            add(chunk);
        }
    }

    /**
     * 追加或覆盖单个 chunk。
     *
     * @param chunk 索引条目
     */
    public void add(IndexedChunk chunk) {
        IndexedChunk previous = byId.put(chunk.id(), chunk);
        if (previous != null) {
            for (String token : previous.tokens()) {
                Set<String> ids = inverted.get(token);
                if (ids != null) {
                    ids.remove(previous.id());
                    if (ids.isEmpty()) {
                        inverted.remove(token);
                    }
                }
            }
        }
        for (String token : chunk.tokens()) {
            inverted.computeIfAbsent(token, t -> ConcurrentHashMap.newKeySet()).add(chunk.id());
        }
    }

    public IndexedChunk get(String id) {
        return byId.get(id);
    }

    public int size() {
        return byId.size();
    }

    /**
     * 按命中 token 数打粗分，返回 TopN。
     *
     * @param query 查询
     * @param topN  条数
     * @return id → 粗分（命中数）
     */
    public List<Map.Entry<String, Double>> search(String query, int topN) {
        List<String> qTokens = SimpleTokenizer.tokenize(query);
        if (qTokens.isEmpty() || topN <= 0) {
            return List.of();
        }
        Map<String, Double> scores = new HashMap<>();
        for (String token : qTokens) {
            Set<String> ids = inverted.getOrDefault(token, Set.of());
            for (String id : ids) {
                scores.merge(id, 1.0, Double::sum);
            }
        }
        List<Map.Entry<String, Double>> ranked = new ArrayList<>(scores.entrySet());
        ranked.sort(Comparator.<Map.Entry<String, Double>>comparingDouble(Map.Entry::getValue)
                .reversed()
                .thenComparing(Map.Entry::getKey));
        if (ranked.size() > topN) {
            return List.copyOf(ranked.subList(0, topN));
        }
        return List.copyOf(ranked);
    }

    /**
     * 查询与文档的词重叠率 ∈ [0,1]。
     *
     * @param query 查询
     * @param id    chunk id
     * @return 重叠率
     */
    public double overlapRatio(String query, String id) {
        List<String> qTokens = SimpleTokenizer.tokenize(query);
        if (qTokens.isEmpty()) {
            return 0;
        }
        IndexedChunk chunk = byId.get(id);
        if (chunk == null || chunk.tokens().isEmpty()) {
            return 0;
        }
        Set<String> qSet = new HashSet<>(qTokens);
        long hit = qSet.stream().filter(chunk.tokens()::contains).count();
        return hit / (double) qSet.size();
    }

    public Map<String, IndexedChunk> snapshot() {
        return Collections.unmodifiableMap(byId);
    }
}
