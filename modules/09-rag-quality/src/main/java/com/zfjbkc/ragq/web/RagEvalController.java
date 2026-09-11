package com.zfjbkc.ragq.web;

import com.zfjbkc.ragq.config.RagQualityProperties;
import com.zfjbkc.ragq.eval.EvalService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 评测 API：naive vs hybrid_rerank。
 */
@RestController
@RequestMapping("/api/rag")
public class RagEvalController {

    private final EvalService evalService;
    private final RagQualityProperties properties;

    public RagEvalController(EvalService evalService, RagQualityProperties properties) {
        this.evalService = evalService;
        this.properties = properties;
    }

    @PostMapping("/eval")
    public ResponseEntity<EvalService.EvalReport> eval(
            @RequestParam(name = "topK", required = false) Integer topK) {
        int k = topK != null && topK > 0 ? topK : properties.getTopK();
        return ResponseEntity.ok(evalService.evaluate(k));
    }
}
