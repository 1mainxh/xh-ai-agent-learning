package com.zfjbkc.obs.web;

import com.zfjbkc.obs.ChatMetrics;
import com.zfjbkc.obs.LogPreview;
import com.zfjbkc.obs.SimpleCircuitBreaker;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.SocketTimeoutException;
import java.util.concurrent.TimeoutException;

/**
 * 对外聊天接口：按 sessionId 隔离会话记忆，失败时返回 HTTP 200 降级文案而非堆栈。
 */
@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private static final Logger log = LoggerFactory.getLogger(ChatController.class);
    private static final String BLANK_ERROR = "sessionId and message must not be blank";

    private final ChatClient chatClient;
    private final ChatMetrics chatMetrics;
    private final SimpleCircuitBreaker circuitBreaker;
    private final boolean forceFail;
    private final int maxPreviewChars;

    /**
     * @param chatClient       带记忆 Advisor 与工具的 ChatClient
     * @param chatMetrics      进程内调用计数
     * @param circuitBreaker   教学熔断
     * @param forceFail        {@code observability.tools.force-fail}；为 true 时不调用模型，直接降级
     * @param maxPreviewChars  日志中 message/answer 最大预览长度
     */
    public ChatController(ChatClient chatClient,
                          ChatMetrics chatMetrics,
                          SimpleCircuitBreaker circuitBreaker,
                          @Value("${observability.tools.force-fail:false}") boolean forceFail,
                          @Value("${observability.log.max-preview-chars:32}") int maxPreviewChars) {
        this.chatClient = chatClient;
        this.chatMetrics = chatMetrics;
        this.circuitBreaker = circuitBreaker;
        this.forceFail = forceFail;
        this.maxPreviewChars = maxPreviewChars;
    }

    /**
     * 同步问答。校验失败返回 400；熔断开路、工具演练失败、模型异常均返回 200 + 降级文案。
     *
     * @param request     含 sessionId 与用户消息
     * @param httpRequest 用于读取 Filter 写入的 traceId
     * @return 最终回答或降级说明，回写同一 sessionId 与 traceId
     */
    @PostMapping
    public ResponseEntity<ChatResponse> chat(@RequestBody(required = false) ChatRequest request,
                                             HttpServletRequest httpRequest) {
        String traceId = resolveTraceId(httpRequest);
        String rawSessionId = request == null || request.sessionId() == null ? "" : request.sessionId();
        if (request == null
                || !StringUtils.hasText(request.sessionId())
                || !StringUtils.hasText(request.message())) {
            log.info("[chat] traceId={} sessionId={} outcome=bad_request user={}",
                    traceId, rawSessionId.trim(),
                    LogPreview.preview(request == null ? null : request.message(), maxPreviewChars));
            return ResponseEntity.badRequest()
                    .body(new ChatResponse(rawSessionId.trim(), traceId, BLANK_ERROR));
        }
        String sessionId = request.sessionId().trim();
        String message = request.message();

        if (!circuitBreaker.allowRequest()) {
            chatMetrics.recordFailure(0);
            log.info("[chat] traceId={} sessionId={} outcome=degraded reason=circuit_open user={}",
                    traceId, sessionId, LogPreview.preview(message, maxPreviewChars));
            return ResponseEntity.ok(new ChatResponse(sessionId, traceId, DegradeMessages.CIRCUIT_OPEN));
        }

        // 配置开关在调用 ChatClient 之前降级，保证单测/演练不依赖模型是否真去调工具
        if (forceFail) {
            chatMetrics.recordToolHit();
            chatMetrics.recordFailure(0);
            circuitBreaker.recordFailure();
            log.info("[chat] traceId={} sessionId={} outcome=degraded reason=force_fail user={}",
                    traceId, sessionId, LogPreview.preview(message, maxPreviewChars));
            return ResponseEntity.ok(new ChatResponse(sessionId, traceId, DegradeMessages.TOOL_FAILURE));
        }

        long start = System.currentTimeMillis();
        try {
            String answer = chatClient.prompt()
                    .user(message)
                    .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, sessionId))
                    .call()
                    .content();
            long latency = System.currentTimeMillis() - start;
            chatMetrics.recordSuccess(latency);
            circuitBreaker.recordSuccess();
            String safeAnswer = answer == null ? "" : answer;
            log.info("[chat] traceId={} sessionId={} outcome=ok latencyMs={} user={} answer={}",
                    traceId, sessionId, latency,
                    LogPreview.preview(message, maxPreviewChars),
                    LogPreview.preview(safeAnswer, maxPreviewChars));
            return ResponseEntity.ok(new ChatResponse(sessionId, traceId, safeAnswer));
        } catch (Exception e) {
            long latency = System.currentTimeMillis() - start;
            chatMetrics.recordFailure(latency);
            circuitBreaker.recordFailure();
            log.error("[chat] traceId={} sessionId={} outcome=degraded latencyMs={} error={}",
                    traceId, sessionId, latency, e.getMessage(), e);
            return ResponseEntity.ok(new ChatResponse(sessionId, traceId, degradeFor(e)));
        }
    }

    /**
     * 优先读 Filter 请求属性，其次 MDC，再次请求头。
     *
     * @param request 当前 HTTP 请求
     * @return 非空 traceId；均缺失时返回空串
     */
    private static String resolveTraceId(HttpServletRequest request) {
        Object attr = request.getAttribute(TraceIdFilter.TRACE_ID_ATTR);
        if (attr instanceof String s && StringUtils.hasText(s)) {
            return s;
        }
        String mdc = MDC.get(TraceIdFilter.MDC_KEY);
        if (StringUtils.hasText(mdc)) {
            return mdc;
        }
        String header = request.getHeader(TraceIdFilter.HEADER);
        return StringUtils.hasText(header) ? header.trim() : "";
    }

    /**
     * 按异常类型选择面向用户的降级文案，避免把堆栈回给客户端。
     *
     * @param error 捕获到的异常
     * @return 降级话术
     */
    static String degradeFor(Throwable error) {
        return isTimeout(error) ? DegradeMessages.MODEL_TIMEOUT : DegradeMessages.MODEL_FAILURE;
    }

    private static boolean isTimeout(Throwable error) {
        Throwable current = error;
        while (current != null) {
            if (current instanceof TimeoutException || current instanceof SocketTimeoutException) {
                return true;
            }
            String message = current.getMessage();
            if (message != null && message.toLowerCase().contains("timeout")) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
}
