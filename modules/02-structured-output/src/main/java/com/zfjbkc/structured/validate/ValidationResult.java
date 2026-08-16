package com.zfjbkc.structured.validate;

import com.zfjbkc.structured.model.TicketClassification;

/**
 * schema 校验结果。
 *
 * <p>失败时保留可读错误信息，供重试时回灌给模型，使其按契约修正输出。
 *
 * @param valid        是否通过校验
 * @param value        通过时的结构化对象；失败时为 {@code null}
 * @param errorMessage 失败原因；成功时为 {@code null}
 */
public record ValidationResult(boolean valid, TicketClassification value, String errorMessage) {

    /**
     * 构造成功结果。
     *
     * @param value 已通过校验的分类对象
     * @return 成功结果
     */
    public static ValidationResult ok(TicketClassification value) {
        return new ValidationResult(true, value, null);
    }

    /**
     * 构造失败结果。
     *
     * @param errorMessage 可读错误，将进入下一轮 Prompt
     * @return 失败结果
     */
    public static ValidationResult fail(String errorMessage) {
        return new ValidationResult(false, null, errorMessage);
    }
}
