package com.zfjbkc.obs.web;

import com.zfjbkc.obs.ChatMetrics;
import com.zfjbkc.obs.SimpleCircuitBreaker;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * force-fail=true 时必须在调用 ChatClient 之前降级，保证验收不依赖工具循环。
 */
@WebMvcTest(ChatController.class)
@Import(TraceIdFilter.class)
@TestPropertySource(properties = "observability.tools.force-fail=true")
class ChatControllerForceFailTest {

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
    void chat_degradesBeforeChatClient_whenForceFailEnabled() throws Exception {
        mockMvc.perform(post("/api/chat")
                        .header("X-Trace-Id", "t-fail")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sessionId\":\"s1\",\"message\":\"触发工具失败\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionId").value("s1"))
                .andExpect(jsonPath("$.traceId").value("t-fail"))
                .andExpect(jsonPath("$.answer").value(DegradeMessages.TOOL_FAILURE))
                .andExpect(content().string(not(containsString("Exception"))))
                .andExpect(content().string(not(containsString("at com."))));

        verify(chatClient, never()).prompt();
    }
}
