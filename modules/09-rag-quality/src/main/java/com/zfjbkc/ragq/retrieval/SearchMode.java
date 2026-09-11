package com.zfjbkc.ragq.retrieval;

/**
 * 检索模式。
 */
public enum SearchMode {
    /** 仅向量 TopK（W8 朴素基线）。 */
    naive,
    /** 向量 + 关键词 RRF。 */
    hybrid,
    /** RRF 后再本地重排。 */
    hybrid_rerank;

    /**
     * 解析请求中的 mode；空白或非法时默认 {@link #hybrid_rerank}。
     *
     * @param raw 原始字符串
     * @return 模式
     */
    public static SearchMode from(String raw) {
        if (raw == null || raw.isBlank()) {
            return hybrid_rerank;
        }
        return SearchMode.valueOf(raw.trim().toLowerCase());
    }
}
