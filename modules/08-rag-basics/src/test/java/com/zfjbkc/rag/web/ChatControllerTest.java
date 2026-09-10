package com.zfjbkc.rag.web;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.document.Document;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ChatController.class)
class ChatControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockBean
    ChatClient chatClient;

    @Test
    void blankMessageReturns400() throws Exception {
        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void successReturnsAnswerAndCitations() throws Exception {
        Document doc = Document.builder()
                .text("ctx")
                .metadata(Map.of("source", "notes/w08-rag-basics.md"))
                .score(0.88)
                .build();
        ChatResponse springResponse = new ChatResponse(List.of(
                new Generation(new AssistantMessage("根据知识库，端口是 8088。"))));
        ChatClientResponse clientResponse = ChatClientResponse.builder()
                .chatResponse(springResponse)
                .context(Map.of(QuestionAnswerAdvisor.RETRIEVED_DOCUMENTS, List.of(doc)))
                .build();

        ChatClient.ChatClientRequestSpec requestSpec = mock(ChatClient.ChatClientRequestSpec.class);
        ChatClient.CallResponseSpec callSpec = mock(ChatClient.CallResponseSpec.class);
        when(chatClient.prompt()).thenReturn(requestSpec);
        when(requestSpec.user(anyString())).thenReturn(requestSpec);
        when(requestSpec.call()).thenReturn(callSpec);
        when(callSpec.chatClientResponse()).thenReturn(clientResponse);

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"Week8 端口？\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("根据知识库，端口是 8088。"))
                .andExpect(jsonPath("$.citations[0].source").value("notes/w08-rag-basics.md"))
                .andExpect(jsonPath("$.citations[0].score").value(0.88));
    }
}
