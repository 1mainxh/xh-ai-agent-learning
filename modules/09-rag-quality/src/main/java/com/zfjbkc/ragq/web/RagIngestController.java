package com.zfjbkc.ragq.web;

import com.zfjbkc.ragq.ingest.DocumentIngestService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 入库 API。
 */
@RestController
@RequestMapping("/api/rag")
public class RagIngestController {

    private final DocumentIngestService ingestService;

    public RagIngestController(DocumentIngestService ingestService) {
        this.ingestService = ingestService;
    }

    @PostMapping("/ingest")
    public ResponseEntity<IngestResponse> ingest(
            @RequestParam(name = "rebuild", defaultValue = "true") boolean rebuild) {
        return ResponseEntity.ok(ingestService.ingest(rebuild));
    }
}
