package com.zfjbkc.obs.web;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 覆盖请求头复用、缺失时生成 UUID，以及 MDC 在请求结束后清理。
 */
class TraceIdFilterTest {

    private final TraceIdFilter filter = new TraceIdFilter();

    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    @Test
    void reusesIncomingHeader() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(TraceIdFilter.HEADER, "t-1");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertEquals("t-1", response.getHeader(TraceIdFilter.HEADER));
        assertEquals("t-1", request.getAttribute(TraceIdFilter.TRACE_ID_ATTR));
        assertNull(MDC.get(TraceIdFilter.MDC_KEY));
    }

    @Test
    void generatesUuidWhenHeaderMissing() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        String[] seenInChain = new String[1];
        FilterChain chain = (req, res) -> {
            seenInChain[0] = MDC.get(TraceIdFilter.MDC_KEY);
        };

        filter.doFilter(request, response, chain);

        String generated = response.getHeader(TraceIdFilter.HEADER);
        assertNotNull(generated);
        assertFalse(generated.isBlank());
        assertEquals(generated, request.getAttribute(TraceIdFilter.TRACE_ID_ATTR));
        assertEquals(generated, seenInChain[0]);
        assertTrue(generated.contains("-"));
        assertNull(MDC.get(TraceIdFilter.MDC_KEY));
    }
}
