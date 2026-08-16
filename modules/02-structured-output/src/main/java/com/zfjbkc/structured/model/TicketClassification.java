package com.zfjbkc.structured.model;

import java.util.Objects;

/**
 * 工单结构化分类结果。
 *
 * <p>对应模型必须输出的 JSON 契约字段；通过校验后才会构造本对象。
 *
 * @param category   分类，取值见 {@link TicketCategories}
 * @param priority   优先级，取值见 {@link TicketPriorities}
 * @param summary    一句话中文摘要
 * @param confidence 模型自评置信度，范围 [0, 1]
 */
public record TicketClassification(
        String category,
        String priority,
        String summary,
        double confidence
) {
    public TicketClassification {
        Objects.requireNonNull(category, "category");
        Objects.requireNonNull(priority, "priority");
        Objects.requireNonNull(summary, "summary");
    }
}
