package com.zfjbkc.ragq.ingest;

import com.zfjbkc.ragq.config.RagQualityConfig;
import com.zfjbkc.ragq.config.RagQualityProperties;
import com.zfjbkc.ragq.retrieval.KeywordIndex;
import com.zfjbkc.ragq.retrieval.SimpleTokenizer;
import com.zfjbkc.ragq.web.IngestResponse;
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
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/**
 * 扫描 Markdown：写入向量库并重建 {@link KeywordIndex}。
 */
@Service
public class DocumentIngestService {

    private static final Logger log = LoggerFactory.getLogger(DocumentIngestService.class);

    private final Path projectRoot;
    private final RagQualityProperties properties;
    private final TokenTextSplitter splitter;
    private final SimpleVectorStore vectorStore;
    private final EmbeddingModel embeddingModel;
    private final KeywordIndex keywordIndex;

    public DocumentIngestService(@Value("${llm.project-root}") String projectRoot,
                                 RagQualityProperties properties,
                                 TokenTextSplitter splitter,
                                 SimpleVectorStore vectorStore,
                                 EmbeddingModel embeddingModel,
                                 KeywordIndex keywordIndex) {
        this.projectRoot = Path.of(projectRoot).toAbsolutePath().normalize();
        this.properties = properties;
        this.splitter = splitter;
        this.vectorStore = vectorStore;
        this.embeddingModel = embeddingModel;
        this.keywordIndex = keywordIndex;
    }

    /**
     * @param rebuild true 全量重建向量落盘并 reload
     * @return 统计
     */
    public IngestResponse ingest(boolean rebuild) {
        List<Document> chunks = loadChunks();
        Set<String> sources = new LinkedHashSet<>();
        for (Document chunk : chunks) {
            Object source = chunk.getMetadata().get("source");
            if (source != null) {
                sources.add(String.valueOf(source));
            }
        }

        var storeFile = RagQualityConfig.resolveVectorFile(
                projectRoot.toString(), properties.getVectorStoreFile());
        if (rebuild) {
            SimpleVectorStore fresh = SimpleVectorStore.builder(embeddingModel).build();
            if (!chunks.isEmpty()) {
                fresh.add(chunks);
            }
            ensureParentDir(storeFile);
            fresh.save(storeFile);
            vectorStore.load(storeFile);
            log.info("Rebuilt vector store: {} chunks -> {}", chunks.size(), storeFile);
        } else {
            if (!chunks.isEmpty()) {
                vectorStore.add(chunks);
            }
            ensureParentDir(storeFile);
            vectorStore.save(storeFile);
            log.info("Appended vector store: {} chunks -> {}", chunks.size(), storeFile);
        }

        rebuildKeywordIndex(chunks);
        return new IngestResponse(chunks.size(), sources.size(), List.copyOf(sources));
    }

    /**
     * 仅根据文档重建关键词索引（启动时向量已 load、关键词为空时使用）。
     */
    public void rebuildKeywordIndexFromDocs() {
        rebuildKeywordIndex(loadChunks());
        log.info("Rebuilt keyword index: {} chunks", keywordIndex.size());
    }

    private void rebuildKeywordIndex(List<Document> chunks) {
        List<KeywordIndex.IndexedChunk> indexed = new ArrayList<>(chunks.size());
        for (Document chunk : chunks) {
            String source = chunk.getMetadata().get("source") == null
                    ? ""
                    : String.valueOf(chunk.getMetadata().get("source"));
            indexed.add(new KeywordIndex.IndexedChunk(
                    chunk.getId(),
                    chunk.getText(),
                    source,
                    new HashMap<>(chunk.getMetadata()),
                    new HashSet<>(SimpleTokenizer.tokenize(chunk.getText()))
            ));
        }
        keywordIndex.rebuild(indexed);
    }

    private List<Document> loadChunks() {
        Path docsRoot = projectRoot.resolve(properties.getDocsPath()).normalize();
        if (!Files.isDirectory(docsRoot)) {
            throw new IllegalStateException("docs path not found: " + docsRoot);
        }
        List<Document> chunks = new ArrayList<>();
        for (Path file : listMarkdown(docsRoot)) {
            String relative = docsRoot.relativize(file).toString().replace('\\', '/');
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
            List<Document> parts = splitter.split(new Document(text, parentMeta));
            for (int i = 0; i < parts.size(); i++) {
                Document part = parts.get(i);
                Map<String, Object> meta = new HashMap<>(part.getMetadata());
                meta.put("source", relative);
                meta.put("chunkIndex", i);
                chunks.add(Document.builder()
                        .id(relative + "#" + i)
                        .text(part.getText())
                        .metadata(meta)
                        .build());
            }
        }
        return chunks;
    }

    private static List<Path> listMarkdown(Path docsRoot) {
        try (Stream<Path> walk = Files.walk(docsRoot)) {
            return walk.filter(Files::isRegularFile)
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
