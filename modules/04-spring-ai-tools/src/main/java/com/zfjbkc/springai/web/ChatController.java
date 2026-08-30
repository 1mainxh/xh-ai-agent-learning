package com.zfjbkc.springai.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 对外聊天接口：验证 Spring AI Tool Calling 是否可用。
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
     * 同步问答；若模型请求工具，ChatClient 会自动执行并回灌。
     *
     * @param request 用户消息
     * @return 最终回答
     */
    @PostMapping
    public ResponseEntity<ChatResponse> chat(@RequestBody ChatRequest request) {
        if (request == null || !StringUtils.hasText(request.message())) {
            return ResponseEntity.badRequest().body(new ChatResponse("message must not be blank"));
        }
        log.info("[chat] user={}", request.message());
        String answer = chatClient.prompt()
                .user(request.message())
                .call()
                .content();
        log.info("[chat] answer={}", answer);
        return ResponseEntity.ok(new ChatResponse(answer == null ? "" : answer));
    }
}
