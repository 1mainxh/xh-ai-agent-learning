package com.zfjbkc.structured.classify;

import com.zfjbkc.hello.model.ChatMessage;
import com.zfjbkc.structured.json.JsonExtractor;
import com.zfjbkc.structured.model.TicketClassification;
import com.zfjbkc.structured.prompt.TicketPromptTemplate;
import com.zfjbkc.structured.validate.TicketClassificationValidator;
import com.zfjbkc.structured.validate.ValidationResult;

import java.util.List;
import java.util.Objects;

/**
 * 结构化工单分类器：调用模型 → 抽 JSON → schema 校验 → 失败重试。
 *
 * <p>核心思想是「契约优先」：不信任模型原文，只接受通过本地校验的结果。
 */
public final class StructuredTicketClassifier {

    private final LlmTextClient llm;
    /** 含首轮在内的最大尝试次数；耗尽后抛出异常而不是返回半残结果。 */
    private final int maxAttempts;
    private final TicketClassificationValidator validator;

    /**
     * @param llm         文本补全客户端（可 mock）
     * @param maxAttempts 最大尝试次数，必须 &gt;= 1
     */
    public StructuredTicketClassifier(LlmTextClient llm, int maxAttempts) {
        this(llm, maxAttempts, new TicketClassificationValidator());
    }

    /**
     * @param llm         文本补全客户端
     * @param maxAttempts 最大尝试次数，必须 &gt;= 1
     * @param validator   JSON 契约校验器
     */
    public StructuredTicketClassifier(
            LlmTextClient llm,
            int maxAttempts,
            TicketClassificationValidator validator
    ) {
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("maxAttempts must be >= 1");
        }
        this.llm = Objects.requireNonNull(llm, "llm");
        this.maxAttempts = maxAttempts;
        this.validator = Objects.requireNonNull(validator, "validator");
    }

    /**
     * 对工单文本做结构化分类。
     *
     * <p>校验失败时会把错误信息回灌进下一轮 Prompt，要求模型按契约修正。
     *
     * @param ticketText  原始工单文本
     * @param temperature 采样温度，用于评测对比
     * @return 通过校验的分类结果
     * @throws IllegalStateException 超过最大重试仍失败时
     */
    public TicketClassification classify(String ticketText, double temperature) {
        String lastError = null;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            List<ChatMessage> messages = TicketPromptTemplate.build(ticketText, lastError);
            String raw = llm.complete(messages, temperature, 256);
            try {
                String json = JsonExtractor.extractObject(raw);
                ValidationResult result = validator.validate(json);
                if (result.valid()) {
                    return result.value();
                }
                lastError = result.errorMessage();
            } catch (IllegalArgumentException e) {
                // 抽不出 JSON 对象时同样进入重试，而不是直接放弃
                lastError = e.getMessage();
            }
        }
        throw new IllegalStateException(
                "Failed to classify after " + maxAttempts + " retries; lastError=" + lastError
        );
    }
}
