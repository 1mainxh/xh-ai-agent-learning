package com.zfjbkc.rag.config;

import com.zfjbkc.rag.embedding.HashEmbeddingModel;
import com.zfjbkc.rag.ingest.DocumentIngestService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.document.MetadataMode;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.openai.OpenAiEmbeddingModel;
import org.springframework.ai.openai.OpenAiEmbeddingOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.util.StringUtils;

import java.io.File;
import java.nio.file.Path;

/**
 * Week 8 装配：独立 Embedding、SimpleVectorStore、切分器、RAG Advisor 与 ChatClient。
 */
@Configuration
@EnableConfigurationProperties(RagProperties.class)
public class RagConfig {

    private static final Logger log = LoggerFactory.getLogger(RagConfig.class);

    /**
     * Embedding 与 Chat 隔离：有 api-key 则走 OpenAI 兼容端点，否则用 Hash 回退。
     *
     * @param properties RAG 配置
     * @return EmbeddingModel（标记 Primary，覆盖 starter 默认 Bean）
     */
    @Bean
    @Primary
    EmbeddingModel embeddingModel(RagProperties properties) {
        RagProperties.Embedding emb = properties.getEmbedding();
        if (StringUtils.hasText(emb.getApiKey())) {
            String baseUrl = StringUtils.hasText(emb.getBaseUrl())
                    ? emb.getBaseUrl()
                    : "https://api.openai.com";
            OpenAiApi api = OpenAiApi.builder()
                    .baseUrl(baseUrl)
                    .apiKey(emb.getApiKey())
                    .build();
            OpenAiEmbeddingOptions options = OpenAiEmbeddingOptions.builder()
                    .model(emb.getModel())
                    .build();
            log.info("Using OpenAiEmbeddingModel baseUrl={} model={}", baseUrl, emb.getModel());
            return new OpenAiEmbeddingModel(api, MetadataMode.EMBED, options);
        }
        log.warn("rag.embedding.api-key empty — using HashEmbeddingModel (dims={}) for local/demo",
                emb.getDimensions());
        return new HashEmbeddingModel(emb.getDimensions());
    }

    /**
     * 进程内向量库；若落盘文件存在则启动时加载。
     *
     * @param embeddingModel Embedding
     * @param properties     RAG 配置
     * @param projectRoot    仓库根
     * @return SimpleVectorStore
     */
    @Bean
    SimpleVectorStore simpleVectorStore(EmbeddingModel embeddingModel,
                                        RagProperties properties,
                                        @Value("${llm.project-root}") String projectRoot) {
        SimpleVectorStore store = SimpleVectorStore.builder(embeddingModel).build();
        File file = resolveVectorFile(projectRoot, properties.getVectorStoreFile());
        if (file.isFile()) {
            log.info("Loading SimpleVectorStore from {}", file.getAbsolutePath());
            store.load(file);
        }
        return store;
    }

    /**
     * @param chunkSize Token 近似窗口
     * @return 切分器
     */
    @Bean
    TokenTextSplitter tokenTextSplitter(RagProperties properties) {
        return TokenTextSplitter.builder()
                .withChunkSize(properties.getChunkSize())
                .build();
    }

    /**
     * @param vectorStore 向量库
     * @param properties  topK / threshold
     * @return QuestionAnswerAdvisor
     */
    @Bean
    QuestionAnswerAdvisor questionAnswerAdvisor(VectorStore vectorStore, RagProperties properties) {
        SearchRequest searchRequest = SearchRequest.builder()
                .topK(properties.getTopK())
                .similarityThreshold(properties.getSimilarityThreshold())
                .build();
        return QuestionAnswerAdvisor.builder(vectorStore)
                .searchRequest(searchRequest)
                .build();
    }

    /**
     * 最小 RAG ChatClient：仅挂 QuestionAnswerAdvisor，不挂 Memory/Tools。
     *
     * @param builder Boot 自动配置的 Builder
     * @param qaAdvisor RAG Advisor
     * @return ChatClient
     */
    @Bean
    ChatClient chatClient(ChatClient.Builder builder, QuestionAnswerAdvisor qaAdvisor) {
        return builder
                .defaultSystem("""
                        你是企业知识助手。请仅依据用户消息中附带的检索上下文作答；
                        若上下文不足以回答，请明确说明无法从知识库得出结论。
                        回答使用简洁中文，必要时可提及文档来源文件名。
                        """)
                .defaultAdvisors(qaAdvisor)
                .build();
    }

    /**
     * 可选：启动自动入库（无落盘且开关打开时）。
     *
     * @param properties RAG 配置
     * @param ingestService 入库服务
     * @param projectRoot 仓库根
     * @return ApplicationRunner
     */
    @Bean
    ApplicationRunner ragStartupIngest(RagProperties properties,
                                       DocumentIngestService ingestService,
                                       @Value("${llm.project-root}") String projectRoot) {
        return args -> {
            if (!properties.isIngestOnStartup()) {
                return;
            }
            File file = resolveVectorFile(projectRoot, properties.getVectorStoreFile());
            if (file.isFile()) {
                log.info("Skip ingest-on-startup: vector file already exists at {}", file);
                return;
            }
            log.info("ingest-on-startup=true and no vector file — rebuilding index");
            ingestService.ingest(true);
        };
    }

    public static File resolveVectorFile(String projectRoot, String relative) {
        return Path.of(projectRoot).resolve(relative).toAbsolutePath().normalize().toFile();
    }
}
