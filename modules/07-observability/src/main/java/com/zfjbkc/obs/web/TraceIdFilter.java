package com.zfjbkc.obs.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * 为每个请求绑定 {@code X-Trace-Id}：写入 MDC、响应头与请求属性，供日志与 Controller 关联。
 */
@Component
public class TraceIdFilter extends OncePerRequestFilter {

    /** 对外请求/响应头。 */
    public static final String HEADER = "X-Trace-Id";

    /** MDC 键，与日志 pattern 中的 {@code %X{traceId}} 对应。 */
    public static final String MDC_KEY = "traceId";

    /** 供 Controller 读取的请求属性名。 */
    public static final String TRACE_ID_ATTR = TraceIdFilter.class.getName() + ".TRACE_ID";

    /**
     * 读取或生成 traceId，贯穿当前请求后清理 MDC，避免线程池串号。
     *
     * @param request     当前请求
     * @param response    当前响应
     * @param filterChain 过滤器链
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String traceId = request.getHeader(HEADER);
        if (!StringUtils.hasText(traceId)) {
            traceId = UUID.randomUUID().toString();
        } else {
            traceId = traceId.trim();
        }
        request.setAttribute(TRACE_ID_ATTR, traceId);
        MDC.put(MDC_KEY, traceId);
        response.setHeader(HEADER, traceId);
        try {
            filterChain.doFilter(request, response);
        } finally {
            MDC.remove(MDC_KEY);
        }
    }
}
