package com.zfjbkc.structured.model;

import java.util.Set;

/**
 * 工单分类枚举常量。
 *
 * <p>作为 Prompt 契约与本地 schema 校验的单一来源，避免两边口径漂移。
 */
public final class TicketCategories {

    /** 允许的 category 取值集合（校验时会统一转大写再比对）。 */
    public static final Set<String> ALL = Set.of(
            "BILLING", "BUG", "FEATURE", "ACCOUNT", "OTHER"
    );

    private TicketCategories() {
    }
}
