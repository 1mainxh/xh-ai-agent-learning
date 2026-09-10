package com.zfjbkc.rag.web;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.document.Document;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 最小 RAG 问答：ChatClient + {@link QuestionAnswerAdvisor}。
 */
@RestController
@RequestMapping("/api")
public class ChatController {

    private final ChatClient chatClient;

    public ChatController(ChatClient chatClient) {
        this.chatClient = chatClient;
    }

    /**
     * 基于向量检索上下文回答问题。
     *
     * @param request 用户消息
     * @return 答案与引用
     */
    @PostMapping("/chat")
    public ResponseEntity<ChatResponse> chat(@RequestBody ChatRequest request) {
        if (request == null || !StringUtils.hasText(request.message())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(new ChatResponse("message 不能为空", List.of()));
        }

        ChatClientResponse clientResponse = chatClient.prompt()
                .user(request.message().trim())
                .call()
                .chatClientResponse();

        String answer = extractAnswer(clientResponse);
        List<ChatResponse.Citation> citations = extractCitations(clientResponse);
        return ResponseEntity.ok(new ChatResponse(answer, citations));
    }

    private static String extractAnswer(ChatClientResponse clientResponse) {
        if (clientResponse == null || clientResponse.chatResponse() == null) {
            return "";
        }
        org.springframework.ai.chat.model.ChatResponse springResponse = clientResponse.chatResponse();
        Generation generation = springResponse.getResult();
        if (generation == null || generation.getOutput() == null) {
            return "";
        }
        AssistantMessage output = generation.getOutput();
        return output.getText() == null ? "" : output.getText();
    }

    private static List<ChatResponse.Citation> extractCitations(ChatClientResponse clientResponse) {
        if (clientResponse == null) {
            return List.of();
        }
        Object raw = null;
        if (clientResponse.context() != null) {
            raw = clientResponse.context().get(QuestionAnswerAdvisor.RETRIEVED_DOCUMENTS);
        }
        if (!(raw instanceof List<?>)) {
            org.springframework.ai.chat.model.ChatResponse springResponse = clientResponse.chatResponse();
            if (springResponse != null && springResponse.getMetadata() != null) {
                raw = springResponse.getMetadata().get(QuestionAnswerAdvisor.RETRIEVED_DOCUMENTS);
            }
        }
        if (!(raw instanceof List<?> docs) || docs.isEmpty()) {
            return List.of();
        }
        List<ChatResponse.Citation> citations = new ArrayList<>();
        for (Object item : docs) {
            if (!(item instanceof Document doc)) {
                continue;
            }
            Map<String, Object> meta = doc.getMetadata();
            String source = meta == null ? null : String.valueOf(meta.getOrDefault("source", ""));
            citations.add(new ChatResponse.Citation(source, doc.getScore()));
        }
        return citations;
    }
}
