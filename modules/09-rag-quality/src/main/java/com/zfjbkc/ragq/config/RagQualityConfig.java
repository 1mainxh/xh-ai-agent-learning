package com.zfjbkc.ragq.config;

import com.zfjbkc.ragq.embedding.HashEmbeddingModel;
import com.zfjbkc.ragq.ingest.DocumentIngestService;
import com.zfjbkc.ragq.retrieval.KeywordIndex;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.MetadataMode;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.openai.OpenAiEmbeddingModel;
import org.springframework.ai.openai.OpenAiEmbeddingOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.SimpleVectorStore;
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
 * Week 9 装配：Embedding、VectorStore、切分、ChatClient（无 QA Advisor，检索自管）。
 */
@Configuration
@EnableConfigurationProperties(RagQualityProperties.class)
public class RagQualityConfig {

    private static final Logger log = LoggerFactory.getLogger(RagQualityConfig.class);

    @Bean
    @Primary
    EmbeddingModel embeddingModel(RagQualityProperties properties) {
        RagQualityProperties.Embedding emb = properties.getEmbedding();
        if (StringUtils.hasText(emb.getApiKey())) {
            String baseUrl = StringUtils.hasText(emb.getBaseUrl())
                    ? emb.getBaseUrl()
                    : "https://api.openai.com";
            OpenAiApi api = OpenAiApi.builder()
                    .baseUrl(baseUrl)
                    .apiKey(emb.getApiKey())
                    .build();
            return new OpenAiEmbeddingModel(
                    api,
                    MetadataMode.EMBED,
                    OpenAiEmbeddingOptions.builder().model(emb.getModel()).build());
        }
        log.warn("rag.embedding.api-key empty — HashEmbeddingModel dims={}", emb.getDimensions());
        return new HashEmbeddingModel(emb.getDimensions());
    }

    @Bean
    SimpleVectorStore simpleVectorStore(EmbeddingModel embeddingModel,
                                        RagQualityProperties properties,
                                        @Value("${llm.project-root}") String projectRoot) {
        SimpleVectorStore store = SimpleVectorStore.builder(embeddingModel).build();
        File file = resolveVectorFile(projectRoot, properties.getVectorStoreFile());
        if (file.isFile()) {
            log.info("Loading SimpleVectorStore from {}", file.getAbsolutePath());
            store.load(file);
        }
        return store;
    }

    @Bean
    TokenTextSplitter tokenTextSplitter(RagQualityProperties properties) {
        return TokenTextSplitter.builder().withChunkSize(properties.getChunkSize()).build();
    }

    @Bean
    ChatClient chatClient(ChatClient.Builder builder) {
        return builder
                .defaultSystem("""
                        你是企业知识助手。请仅依据用户消息中的「检索上下文」作答。
                        回答简洁中文；引用时提及来源文件名。
                        若上下文明显不足以回答，明确说明无法从知识库得出结论。
                        """)
                .build();
    }

    @Bean
    ApplicationRunner ragQualityStartup(RagQualityProperties properties,
                                        DocumentIngestService ingestService,
                                        KeywordIndex keywordIndex,
                                        @Value("${llm.project-root}") String projectRoot) {
        return args -> {
            File vectorFile = resolveVectorFile(projectRoot, properties.getVectorStoreFile());
            if (properties.isIngestOnStartup() && !vectorFile.isFile()) {
                log.info("ingest-on-startup: rebuilding indexes");
                ingestService.ingest(true);
                return;
            }
            if (vectorFile.isFile() && keywordIndex.size() == 0) {
                ingestService.rebuildKeywordIndexFromDocs();
            }
        };
    }

    public static File resolveVectorFile(String projectRoot, String relative) {
        return Path.of(projectRoot).resolve(relative).toAbsolutePath().normalize().toFile();
    }
}
