package com.zfjbkc.obs.web;

import com.zfjbkc.obs.ChatMetrics;
import com.zfjbkc.obs.SimpleCircuitBreaker;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ChatClient.CallResponseSpec;
import org.springframework.ai.chat.client.ChatClient.ChatClientRequestSpec;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.function.Consumer;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 覆盖空白校验、成功回写、ChatClient 异常降级与熔断开路。
 */
@WebMvcTest(ChatController.class)
@Import(TraceIdFilter.class)
class ChatControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ChatClient chatClient;

    @MockBean
    private ChatMetrics chatMetrics;

    @MockBean
    private SimpleCircuitBreaker circuitBreaker;

    @BeforeEach
    void allowRequests() {
        when(circuitBreaker.allowRequest()).thenReturn(true);
    }

    @Test
    void chat_rejectsBlankMessage_withTraceId() throws Exception {
        mockMvc.perform(post("/api/chat")
                        .header("X-Trace-Id", "t-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sessionId\":\"s1\",\"message\":\"  \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(header().string("X-Trace-Id", "t-1"))
                .andExpect(jsonPath("$.sessionId").value("s1"))
                .andExpect(jsonPath("$.traceId").value("t-1"))
                .andExpect(jsonPath("$.answer").value(containsString("must not be blank")));
    }

    @Test
    void chat_rejectsBlankSessionId_withTraceId() throws Exception {
        mockMvc.perform(post("/api/chat")
                        .header("X-Trace-Id", "t-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sessionId\":\"  \",\"message\":\"你好\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.traceId").value("t-1"))
                .andExpect(jsonPath("$.answer").value(containsString("must not be blank")));
    }

    @Test
    void chat_returnsAnswerWithSameSessionIdAndTraceId() throws Exception {
        stubChatClientAnswer("你好，小明");

        mockMvc.perform(post("/api/chat")
                        .header("X-Trace-Id", "t-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sessionId\":\"s1\",\"message\":\"你好\"}"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Trace-Id", "t-1"))
                .andExpect(jsonPath("$.sessionId").value("s1"))
                .andExpect(jsonPath("$.traceId").value("t-1"))
                .andExpect(jsonPath("$.answer").value("你好，小明"));
    }

    @Test
    void chat_degradesWhenChatClientThrows_withoutStackInBody() throws Exception {
        when(chatClient.prompt()).thenThrow(new RuntimeException("boom from com.zfjbkc.obs.Evil"));

        mockMvc.perform(post("/api/chat")
                        .header("X-Trace-Id", "t-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sessionId\":\"s1\",\"message\":\"触发失败\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionId").value("s1"))
                .andExpect(jsonPath("$.traceId").value("t-1"))
                .andExpect(jsonPath("$.answer").value(DegradeMessages.MODEL_FAILURE))
                .andExpect(content().string(not(containsString("Exception"))))
                .andExpect(content().string(not(containsString("at com."))));
    }

    @Test
    void chat_degradesWhenCircuitOpen_withoutCallingChatClient() throws Exception {
        when(circuitBreaker.allowRequest()).thenReturn(false);

        mockMvc.perform(post("/api/chat")
                        .header("X-Trace-Id", "t-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sessionId\":\"s1\",\"message\":\"你好\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value(DegradeMessages.CIRCUIT_OPEN))
                .andExpect(content().string(not(containsString("Exception"))));

        verify(chatClient, never()).prompt();
    }

    /**
     * 兼容 {@code prompt().user().advisors(Consumer).call().content()}。
     */
    @SuppressWarnings("unchecked")
    private void stubChatClientAnswer(String answer) {
        ChatClientRequestSpec promptSpec = mock(ChatClientRequestSpec.class);
        CallResponseSpec callSpec = mock(CallResponseSpec.class);
        when(chatClient.prompt()).thenReturn(promptSpec);
        when(promptSpec.user(anyString())).thenReturn(promptSpec);
        when(promptSpec.advisors(any(Consumer.class))).thenReturn(promptSpec);
        when(promptSpec.call()).thenReturn(callSpec);
        when(callSpec.content()).thenReturn(answer);
    }
}
