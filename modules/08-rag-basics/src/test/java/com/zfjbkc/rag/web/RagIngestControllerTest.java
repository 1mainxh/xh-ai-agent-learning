package com.zfjbkc.rag.web;

import com.zfjbkc.rag.ingest.DocumentIngestService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = RagIngestController.class)
class RagIngestControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockBean
    DocumentIngestService ingestService;

    @Test
    void ingestDefaultsRebuildTrue() throws Exception {
        when(ingestService.ingest(true))
                .thenReturn(new IngestResponse(3, 1, List.of("notes/a.md")));

        mockMvc.perform(post("/api/rag/ingest"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.chunkCount").value(3))
                .andExpect(jsonPath("$.sourceFiles").value(1));

        verify(ingestService).ingest(eq(true));
    }
}
