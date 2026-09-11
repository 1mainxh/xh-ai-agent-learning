package com.zfjbkc.ragq.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Week 9 RAG 质量相关配置：Hybrid、Rerank、拒答阈值与 Embedding。
 */
@ConfigurationProperties(prefix = "rag")
public class RagQualityProperties {

    private String docsPath = "doc";
    private String vectorStoreFile = "data/rag-quality-vector-store.json";
    private boolean ingestOnStartup = false;
    private int topK = 4;
    private double similarityThreshold = 0.0;
    private int chunkSize = 800;
    /** 最高检索分低于该值则拒答（不调 Chat）。 */
    private double refuseScoreThreshold = 0.15;

    private final Hybrid hybrid = new Hybrid();
    private final Rerank rerank = new Rerank();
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

    public double getRefuseScoreThreshold() {
        return refuseScoreThreshold;
    }

    public void setRefuseScoreThreshold(double refuseScoreThreshold) {
        this.refuseScoreThreshold = refuseScoreThreshold;
    }

    public Hybrid getHybrid() {
        return hybrid;
    }

    public Rerank getRerank() {
        return rerank;
    }

    public Embedding getEmbedding() {
        return embedding;
    }

    public static class Hybrid {
        private int vectorTopN = 12;
        private int keywordTopN = 12;
        private int rrfK = 60;

        public int getVectorTopN() {
            return vectorTopN;
        }

        public void setVectorTopN(int vectorTopN) {
            this.vectorTopN = vectorTopN;
        }

        public int getKeywordTopN() {
            return keywordTopN;
        }

        public void setKeywordTopN(int keywordTopN) {
            this.keywordTopN = keywordTopN;
        }

        public int getRrfK() {
            return rrfK;
        }

        public void setRrfK(int rrfK) {
            this.rrfK = rrfK;
        }
    }

    public static class Rerank {
        private double alpha = 0.6;
        private double beta = 0.4;
        private int candidateMultiplier = 3;

        public double getAlpha() {
            return alpha;
        }

        public void setAlpha(double alpha) {
            this.alpha = alpha;
        }

        public double getBeta() {
            return beta;
        }

        public void setBeta(double beta) {
            this.beta = beta;
        }

        public int getCandidateMultiplier() {
            return candidateMultiplier;
        }

        public void setCandidateMultiplier(int candidateMultiplier) {
            this.candidateMultiplier = candidateMultiplier;
        }
    }

    public static class Embedding {
        private String baseUrl = "";
        private String apiKey = "";
        private String model = "text-embedding-3-small";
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
