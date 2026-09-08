package com.zfjbkc.session.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 对外聊天接口：按 sessionId 隔离会话记忆。
 */
@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private static final Logger log = LoggerFactory.getLogger(ChatController.class);

    private final ChatClient chatClient;

    public ChatController(ChatClient chatClient) {
        this.chatClient = chatClient;
    }

    /**
     * 同步问答；同一 sessionId 的历史由 {@link ChatMemory} 维护。
     *
     * @param request 含 sessionId 与用户消息
     * @return 最终回答，回写同一 sessionId
     */
    @PostMapping
    public ResponseEntity<ChatResponse> chat(@RequestBody ChatRequest request) {
        if (request == null
                || !StringUtils.hasText(request.sessionId())
                || !StringUtils.hasText(request.message())) {
            return ResponseEntity.badRequest()
                    .body(new ChatResponse(
                            request == null ? "" : (request.sessionId() == null ? "" : request.sessionId()),
                            "sessionId and message must not be blank"));
        }
        String sessionId = request.sessionId().trim();
        log.info("[chat] sessionId={} user={}", sessionId, request.message());
        String answer = chatClient.prompt()
                .user(request.message())
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, sessionId))
                .call()
                .content();
        log.info("[chat] sessionId={} answer={}", sessionId, answer);
        return ResponseEntity.ok(new ChatResponse(sessionId, answer == null ? "" : answer));
    }
}
