package com.zfjbkc.rag.web;

import com.zfjbkc.rag.config.RagProperties;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = RagSearchController.class)
@org.springframework.context.annotation.Import(RagSearchControllerTest.TestBeans.class)
class RagSearchControllerTest {

    @TestConfiguration
    static class TestBeans {
        @Bean
        RagProperties ragProperties() {
            return new RagProperties();
        }
    }

    @Autowired
    MockMvc mockMvc;

    @MockBean
    VectorStore vectorStore;

    @Test
    void blankQueryReturns400() throws Exception {
        mockMvc.perform(post("/api/rag/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"query\":\"  \"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void searchReturnsHitsWithScore() throws Exception {
        Document doc = Document.builder()
                .id("notes/a.md#0")
                .text("Week 8 使用 SimpleVectorStore")
                .metadata(Map.of("source", "notes/a.md", "chunkIndex", 0))
                .score(0.91)
                .build();
        when(vectorStore.similaritySearch(any(SearchRequest.class))).thenReturn(List.of(doc));

        mockMvc.perform(post("/api/rag/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"query\":\"SimpleVectorStore\",\"topK\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.query").value("SimpleVectorStore"))
                .andExpect(jsonPath("$.hits[0].content").value("Week 8 使用 SimpleVectorStore"))
                .andExpect(jsonPath("$.hits[0].score").value(0.91))
                .andExpect(jsonPath("$.hits[0].metadata.source").value("notes/a.md"));
    }
}
