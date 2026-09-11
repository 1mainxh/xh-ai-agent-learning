package com.zfjbkc.ragq.web;

import com.zfjbkc.ragq.config.RagQualityProperties;
import com.zfjbkc.ragq.retrieval.HybridRetrievalService;
import com.zfjbkc.ragq.retrieval.ScoredHit;
import com.zfjbkc.ragq.retrieval.SearchMode;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 多模式检索 API。
 */
@RestController
@RequestMapping("/api/rag")
public class RagSearchController {

    private final HybridRetrievalService retrievalService;
    private final RagQualityProperties properties;

    public RagSearchController(HybridRetrievalService retrievalService, RagQualityProperties properties) {
        this.retrievalService = retrievalService;
        this.properties = properties;
    }

    @PostMapping("/search")
    public ResponseEntity<?> search(@RequestBody SearchRequestDto request) {
        if (request == null || !StringUtils.hasText(request.query())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new SearchResponse("", "naive", List.of()));
        }
        SearchMode mode;
        try {
            mode = SearchMode.from(request.mode());
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new SearchResponse(request.query(), request.mode(), List.of()));
        }
        int topK = request.topK() != null && request.topK() > 0 ? request.topK() : properties.getTopK();
        List<ScoredHit> hits = retrievalService.search(request.query().trim(), topK, mode);
        return ResponseEntity.ok(new SearchResponse(request.query().trim(), mode.name(), hits));
    }
}
