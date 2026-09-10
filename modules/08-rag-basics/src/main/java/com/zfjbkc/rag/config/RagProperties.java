package com.zfjbkc.rag.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Week 8 RAG 可调参数：文档路径、向量落盘、切分窗口、检索 TopK 与独立 Embedding 端点。
 */
@ConfigurationProperties(prefix = "rag")
public class RagProperties {

    /** 相对仓库根的文档目录，默认 {@code doc}。 */
    private String docsPath = "doc";

    /** 相对仓库根的 SimpleVectorStore JSON 落盘路径。 */
    private String vectorStoreFile = "data/rag-vector-store.json";

    /** 启动时若无落盘索引是否自动入库。 */
    private boolean ingestOnStartup = false;

    /** 默认检索条数。 */
    private int topK = 4;

    /** 相似度阈值；0.0 表示接受全部候选后再截断 TopK（须在 [0,1]）。 */
    private double similarityThreshold = 0.0;

    /** TokenTextSplitter 目标 chunk 大小（近似 token）。 */
    private int chunkSize = 800;

    /**
     * 窗口重叠（概念配置）。当前 Spring AI {@code TokenTextSplitter} 无 overlap 参数，
     * 仅保留便于笔记对照。
     */
    private int chunkOverlap = 100;

    private final Embedding embedding = new Embedding();

    public String getDocsPath() {
        return docsPath;
    }

    public void setDocsPath(String docsPath) {
        this.docsPath = docsPath;
    }

    public String getVectorStoreFile() {
        return vectorStoreFile;
    }

    public void setVectorStoreFile(String vectorStoreFile) {
        this.vectorStoreFile = vectorStoreFile;
    }

    public boolean isIngestOnStartup() {
        return ingestOnStartup;
    }

    public void setIngestOnStartup(boolean ingestOnStartup) {
        this.ingestOnStartup = ingestOnStartup;
    }

    public int getTopK() {
        return topK;
    }

    public void setTopK(int topK) {
        this.topK = topK;
    }

    public double getSimilarityThreshold() {
        return similarityThreshold;
    }

    public void setSimilarityThreshold(double similarityThreshold) {
        this.similarityThreshold = similarityThreshold;
    }

    public int getChunkSize() {
        return chunkSize;
    }

    public void setChunkSize(int chunkSize) {
        this.chunkSize = chunkSize;
    }

    public int getChunkOverlap() {
        return chunkOverlap;
    }

    public void setChunkOverlap(int chunkOverlap) {
        this.chunkOverlap = chunkOverlap;
    }

    public Embedding getEmbedding() {
        return embedding;
    }

    /**
     * 独立于 Chat 的 Embedding 端点配置。
     */
    public static class Embedding {

        private String baseUrl = "";

        private String apiKey = "";

        private String model = "text-embedding-3-small";

        /** HashEmbeddingModel 维度（仅无 api-key 时生效）。 */
        private int dimensions = 64;

        public String getBaseUrl() {
            return baseUrl;
        }

        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
        }

        public String getApiKey() {
            return apiKey;
        }

        public void setApiKey(String apiKey) {
            this.apiKey = apiKey;
        }

        public String getModel() {
            return model;
        }

        public void setModel(String model) {
            this.model = model;
        }

        public int getDimensions() {
            return dimensions;
        }

        public void setDimensions(int dimensions) {
            this.dimensions = dimensions;
        }
    }
}
