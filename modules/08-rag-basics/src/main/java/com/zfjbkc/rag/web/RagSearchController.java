package com.zfjbkc.rag.web;

import com.zfjbkc.rag.config.RagProperties;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;

/**
 * 向量检索 API：返回 TopK 片段与相似度。
 */
@RestController
@RequestMapping("/api/rag")
public class RagSearchController {

    private final VectorStore vectorStore;
    private final RagProperties properties;

    public RagSearchController(VectorStore vectorStore, RagProperties properties) {
        this.vectorStore = vectorStore;
        this.properties = properties;
    }

    /**
     * 相似度检索。
     *
     * @param request 查询与可选 topK
     * @return 命中列表
     */
    @PostMapping("/search")
    public ResponseEntity<?> search(@RequestBody SearchRequestDto request) {
        if (request == null || !StringUtils.hasText(request.query())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new SearchResponse("", List.of()));
        }
        int topK = request.topK() != null && request.topK() > 0
                ? request.topK()
                : properties.getTopK();
        SearchRequest searchRequest = SearchRequest.builder()
                .query(request.query().trim())
                .topK(topK)
                .similarityThreshold(properties.getSimilarityThreshold())
                .build();
        List<Document> docs = vectorStore.similaritySearch(searchRequest);
        List<SearchHit> hits = docs.stream()
                .map(d -> new SearchHit(
                        d.getText(),
                        d.getScore(),
                        d.getMetadata() == null ? new HashMap<>() : new HashMap<>(d.getMetadata())))
                .toList();
        return ResponseEntity.ok(new SearchResponse(request.query().trim(), hits));
    }
}
