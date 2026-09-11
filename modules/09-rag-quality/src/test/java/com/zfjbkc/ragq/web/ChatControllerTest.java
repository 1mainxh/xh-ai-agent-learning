package com.zfjbkc.ragq.web;

import com.zfjbkc.ragq.config.RagQualityProperties;
import com.zfjbkc.ragq.retrieval.HybridRetrievalService;
import com.zfjbkc.ragq.retrieval.ScoredHit;
import com.zfjbkc.ragq.retrieval.SearchMode;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ChatController.class)
@Import(ChatControllerTest.TestBeans.class)
class ChatControllerTest {

    @TestConfiguration
    static class TestBeans {
        @Bean
        RagQualityProperties props() {
            RagQualityProperties p = new RagQualityProperties();
            p.setRefuseScoreThreshold(0.2);
            return p;
        }
    }

    @Autowired
    MockMvc mockMvc;

    @MockBean
    ChatClient chatClient;

    @MockBean
    HybridRetrievalService retrievalService;

    @Test
    void refusesWhenNoHitsWithoutCallingLlm() throws Exception {
        when(retrievalService.search(anyString(), anyInt(), any(SearchMode.class)))
                .thenReturn(List.of());

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"无关问题\",\"mode\":\"naive\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.refused").value(true))
                .andExpect(jsonPath("$.answer").value(ChatController.REFUSE_MESSAGE));

        verify(chatClient, never()).prompt();
    }

    @Test
    void answersWithCitations() throws Exception {
        when(retrievalService.search(anyString(), anyInt(), eq(SearchMode.hybrid_rerank)))
                .thenReturn(List.of(new ScoredHit(
                        "w08.md#0",
                        "端口 8088",
                        "notes/w08-rag-basics.md",
                        Map.of("source", "notes/w08-rag-basics.md"),
                        0.9, 1.0, 0.03, 0.85, 0.85
                )));

        ChatClient.ChatClientRequestSpec requestSpec = mock(ChatClient.ChatClientRequestSpec.class);
        ChatClient.CallResponseSpec callSpec = mock(ChatClient.CallResponseSpec.class);
        when(chatClient.prompt()).thenReturn(requestSpec);
        when(requestSpec.user(anyString())).thenReturn(requestSpec);
        when(requestSpec.call()).thenReturn(callSpec);
        when(callSpec.content()).thenReturn("端口是 8088。");

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"端口？\",\"mode\":\"hybrid_rerank\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.refused").value(false))
                .andExpect(jsonPath("$.answer").value("端口是 8088。"))
                .andExpect(jsonPath("$.citations[0].source").value("notes/w08-rag-basics.md"));
    }
}
