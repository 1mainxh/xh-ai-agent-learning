package com.zfjbkc.rag.ingest;

import com.zfjbkc.rag.config.RagProperties;
import com.zfjbkc.rag.embedding.HashEmbeddingModel;
import com.zfjbkc.rag.web.IngestResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.ai.document.Document;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.SimpleVectorStore;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DocumentIngestServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void splitOnlyAttachesSourceAndChunkIndex() {
        RagProperties props = new RagProperties();
        props.setChunkSize(50);
        DocumentIngestService service = newService(props);

        String text = "第一段内容。".repeat(40);
        List<Document> chunks = service.splitOnly("notes/demo.md", text);
        assertFalse(chunks.isEmpty());
        assertEquals("notes/demo.md", chunks.get(0).getMetadata().get("source"));
        assertEquals(0, chunks.get(0).getMetadata().get("chunkIndex"));
        assertTrue(chunks.get(0).getId().startsWith("notes/demo.md#"));
    }

    @Test
    void ingestRebuildWritesAndSearchable() throws Exception {
        Path docs = tempDir.resolve("doc");
        Files.createDirectories(docs);
        Files.writeString(docs.resolve("a.md"),
                "SimpleVectorStore 用于 Week8 本地向量检索演练。".repeat(20),
                StandardCharsets.UTF_8);

        RagProperties props = new RagProperties();
        props.setDocsPath("doc");
        props.setVectorStoreFile("data/rag-vector-store.json");
        props.setChunkSize(80);
        props.getEmbedding().setDimensions(32);

        HashEmbeddingModel embedding = new HashEmbeddingModel(32);
        SimpleVectorStore store = SimpleVectorStore.builder(embedding).build();
        TokenTextSplitter splitter = TokenTextSplitter.builder().withChunkSize(80).build();
        DocumentIngestService service = new DocumentIngestService(
                tempDir.toString(), props, splitter, store, embedding);

        IngestResponse response = service.ingest(true);
        assertTrue(response.chunkCount() > 0);
        assertEquals(1, response.sourceFiles());
        assertTrue(Files.isRegularFile(tempDir.resolve("data/rag-vector-store.json")));

        List<Document> hits = store.similaritySearch(SearchRequest.builder()
                .query("SimpleVectorStore Week8")
                .topK(3)
                .similarityThresholdAll()
                .build());
        assertFalse(hits.isEmpty());
        assertTrue(hits.get(0).getScore() != null);
    }

    private DocumentIngestService newService(RagProperties props) {
        HashEmbeddingModel embedding = new HashEmbeddingModel(16);
        SimpleVectorStore store = SimpleVectorStore.builder(embedding).build();
        TokenTextSplitter splitter = TokenTextSplitter.builder()
                .withChunkSize(props.getChunkSize())
                .build();
        return new DocumentIngestService(tempDir.toString(), props, splitter, store, embedding);
    }
}
