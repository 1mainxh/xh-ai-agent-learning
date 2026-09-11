package com.zfjbkc.ragq.web;

import com.zfjbkc.ragq.config.RagQualityProperties;
import com.zfjbkc.ragq.retrieval.HybridRetrievalService;
import com.zfjbkc.ragq.retrieval.ScoredHit;
import com.zfjbkc.ragq.retrieval.SearchMode;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * RAG Chat：先检索再注入上下文；低分/无命中拒答。
 */
@RestController
@RequestMapping("/api")
public class ChatController {

    public static final String REFUSE_MESSAGE = "知识库检索结果不足，无法可靠回答该问题。";

    private final ChatClient chatClient;
    private final HybridRetrievalService retrievalService;
    private final RagQualityProperties properties;

    public ChatController(ChatClient chatClient,
                          HybridRetrievalService retrievalService,
                          RagQualityProperties properties) {
        this.chatClient = chatClient;
        this.retrievalService = retrievalService;
        this.properties = properties;
    }

    @PostMapping("/chat")
    public ResponseEntity<ChatResponse> chat(@RequestBody ChatRequest request) {
        if (request == null || !StringUtils.hasText(request.message())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ChatResponse("message 不能为空", true, "naive", List.of()));
        }
        SearchMode mode;
        try {
            mode = SearchMode.from(request.mode());
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ChatResponse("非法 mode", true, request.mode(), List.of()));
        }
        int topK = request.topK() != null && request.topK() > 0 ? request.topK() : properties.getTopK();
        List<ScoredHit> hits = retrievalService.search(request.message().trim(), topK, mode);
        List<ChatResponse.Citation> citations = toCitations(hits);

        if (shouldRefuse(hits)) {
            return ResponseEntity.ok(new ChatResponse(REFUSE_MESSAGE, true, mode.name(), citations));
        }

        String context = hits.stream()
                .map(h -> "[source=" + h.source() + " score=" + String.format("%.4f", h.finalScore()) + "]\n"
                        + h.content())
                .collect(Collectors.joining("\n\n---------------------\n\n"));
        String userPrompt = """
                用户问题：
                %s

                检索上下文：
                ---------------------
                %s
                ---------------------
                """.formatted(request.message().trim(), context);

        String answer = chatClient.prompt().user(userPrompt).call().content();
        return ResponseEntity.ok(new ChatResponse(
                answer == null ? "" : answer,
                false,
                mode.name(),
                citations
        ));
    }

    private boolean shouldRefuse(List<ScoredHit> hits) {
        if (hits == null || hits.isEmpty()) {
            return true;
        }
        return hits.get(0).finalScore() < properties.getRefuseScoreThreshold();
    }

    private static List<ChatResponse.Citation> toCitations(List<ScoredHit> hits) {
        List<ChatResponse.Citation> list = new ArrayList<>();
        for (ScoredHit hit : hits) {
            list.add(new ChatResponse.Citation(hit.source(), hit.finalScore()));
        }
        return list;
    }
}
