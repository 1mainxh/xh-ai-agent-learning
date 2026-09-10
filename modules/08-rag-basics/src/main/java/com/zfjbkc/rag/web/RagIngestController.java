package com.zfjbkc.rag.web;

import com.zfjbkc.rag.ingest.DocumentIngestService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 文档入库 API。
 */
@RestController
@RequestMapping("/api/rag")
public class RagIngestController {

    private final DocumentIngestService ingestService;

    public RagIngestController(DocumentIngestService ingestService) {
        this.ingestService = ingestService;
    }

    /**
     * 扫描配置的 docs 目录并写入向量库。
     *
     * @param rebuild 默认 true：全量重建；false 为追加
     * @return 入库统计
     */
    @PostMapping("/ingest")
    public ResponseEntity<IngestResponse> ingest(
            @RequestParam(name = "rebuild", defaultValue = "true") boolean rebuild) {
        return ResponseEntity.ok(ingestService.ingest(rebuild));
    }
}
