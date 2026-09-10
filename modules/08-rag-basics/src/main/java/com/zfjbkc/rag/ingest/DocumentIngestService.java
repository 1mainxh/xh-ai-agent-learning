package com.zfjbkc.rag.ingest;

import com.zfjbkc.rag.config.RagConfig;
import com.zfjbkc.rag.config.RagProperties;
import com.zfjbkc.rag.web.IngestResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/**
 * 扫描文档目录下全部 Markdown，切分后写入 {@link SimpleVectorStore} 并落盘。
 */
@Service
public class DocumentIngestService {

    private static final Logger log = LoggerFactory.getLogger(DocumentIngestService.class);

    private final Path projectRoot;
    private final RagProperties properties;
    private final TokenTextSplitter splitter;
    private final SimpleVectorStore vectorStore;
    private final EmbeddingModel embeddingModel;

    /**
     * @param projectRoot    仓库根
     * @param properties     RAG 配置
     * @param splitter       切分器
     * @param vectorStore    向量库 Bean
     * @param embeddingModel 用于重建时临时库
     */
    public DocumentIngestService(@Value("${llm.project-root}") String projectRoot,
                                 RagProperties properties,
                                 TokenTextSplitter splitter,
                                 SimpleVectorStore vectorStore,
                                 EmbeddingModel embeddingModel) {
        this.projectRoot = Path.of(projectRoot).toAbsolutePath().normalize();
        this.properties = properties;
        this.splitter = splitter;
        this.vectorStore = vectorStore;
        this.embeddingModel = embeddingModel;
    }

    /**
     * 执行入库。
     *
     * @param rebuild {@code true} 时用全新索引覆盖落盘并 reload Bean；{@code false} 仅追加
     * @return 入库统计
     */
    public IngestResponse ingest(boolean rebuild) {
        Path docsRoot = projectRoot.resolve(properties.getDocsPath()).normalize();
        if (!Files.isDirectory(docsRoot)) {
            throw new IllegalStateException("docs path not found: " + docsRoot);
        }

        List<Path> markdownFiles = listMarkdown(docsRoot);
        List<Document> chunks = new ArrayList<>();
        Set<String> sources = new LinkedHashSet<>();

        for (Path file : markdownFiles) {
            String relative = docsRoot.relativize(file).toString().replace('\\', '/');
            sources.add(relative);
            String text;
            try {
                text = Files.readString(file, StandardCharsets.UTF_8);
            } catch (IOException e) {
                throw new IllegalStateException("failed to read " + file, e);
            }
            if (text.isBlank()) {
                continue;
            }
            Map<String, Object> parentMeta = new HashMap<>();
            parentMeta.put("source", relative);
            Document parent = new Document(text, parentMeta);
            List<Document> parts = splitter.split(parent);
            for (int i = 0; i < parts.size(); i++) {
                Document part = parts.get(i);
                Map<String, Object> meta = new HashMap<>(part.getMetadata());
                meta.put("source", relative);
                meta.put("chunkIndex", i);
                String id = relative + "#" + i;
                chunks.add(Document.builder()
                        .id(id)
                        .text(part.getText())
                        .metadata(meta)
                        .build());
            }
        }

        var storeFile = RagConfig.resolveVectorFile(
                projectRoot.toString(), properties.getVectorStoreFile());
        if (rebuild) {
            SimpleVectorStore fresh = SimpleVectorStore.builder(embeddingModel).build();
            if (!chunks.isEmpty()) {
                fresh.add(chunks);
            }
            ensureParentDir(storeFile);
            fresh.save(storeFile);
            vectorStore.load(storeFile);
            log.info("Rebuilt vector store: {} chunks from {} files -> {}",
                    chunks.size(), sources.size(), storeFile.getAbsolutePath());
        } else {
            if (!chunks.isEmpty()) {
                vectorStore.add(chunks);
            }
            ensureParentDir(storeFile);
            vectorStore.save(storeFile);
            log.info("Appended vector store: {} chunks from {} files -> {}",
                    chunks.size(), sources.size(), storeFile.getAbsolutePath());
        }

        return new IngestResponse(chunks.size(), sources.size(), List.copyOf(sources));
    }

    /**
     * 仅切分、不入库，便于单测校验元数据。
     *
     * @param relativeSource 相对 docs 根的路径
     * @param text           原文
     * @return 切分后的 Document 列表
     */
    public List<Document> splitOnly(String relativeSource, String text) {
        Map<String, Object> parentMeta = new HashMap<>();
        parentMeta.put("source", relativeSource);
        List<Document> parts = splitter.split(new Document(text, parentMeta));
        List<Document> result = new ArrayList<>(parts.size());
        for (int i = 0; i < parts.size(); i++) {
            Document part = parts.get(i);
            Map<String, Object> meta = new HashMap<>(part.getMetadata());
            meta.put("source", relativeSource);
            meta.put("chunkIndex", i);
            result.add(Document.builder()
                    .id(relativeSource + "#" + i)
                    .text(part.getText())
                    .metadata(meta)
                    .build());
        }
        return result;
    }

    private static List<Path> listMarkdown(Path docsRoot) {
        try (Stream<Path> walk = Files.walk(docsRoot)) {
            return walk
                    .filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().toLowerCase().endsWith(".md"))
                    .sorted()
                    .toList();
        } catch (IOException e) {
            throw new IllegalStateException("failed to walk " + docsRoot, e);
        }
    }

    private static void ensureParentDir(java.io.File storeFile) {
        java.io.File parent = storeFile.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IllegalStateException("cannot create directory: " + parent);
        }
    }
}
