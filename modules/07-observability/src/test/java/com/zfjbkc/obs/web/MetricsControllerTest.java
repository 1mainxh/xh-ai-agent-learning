package com.zfjbkc.obs.web;

import com.zfjbkc.obs.ChatMetrics;
import com.zfjbkc.obs.SimpleCircuitBreaker;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 覆盖指标快照字段。
 */
@WebMvcTest(MetricsController.class)
class MetricsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ChatMetrics chatMetrics;

    @MockBean
    private SimpleCircuitBreaker circuitBreaker;

    @Test
    void metrics_returnsSnapshot() throws Exception {
        when(chatMetrics.getTotalCalls()).thenReturn(3L);
        when(chatMetrics.getFailures()).thenReturn(1L);
        when(chatMetrics.getToolHits()).thenReturn(2L);
        when(chatMetrics.getLastLatencyMs()).thenReturn(40L);
        when(circuitBreaker.isOpen()).thenReturn(true);

        mockMvc.perform(get("/api/metrics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.calls").value(3))
                .andExpect(jsonPath("$.failures").value(1))
                .andExpect(jsonPath("$.toolHits").value(2))
                .andExpect(jsonPath("$.lastLatencyMs").value(40))
                .andExpect(jsonPath("$.breakerOpen").value(true));
    }
}
