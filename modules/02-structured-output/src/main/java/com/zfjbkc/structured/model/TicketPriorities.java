package com.zfjbkc.structured.model;

import java.util.Set;

/**
 * 工单优先级枚举常量。
 *
 * <p>与模型输出契约保持一致；非法优先级会在校验阶段被拒绝并触发重试。
 */
public final class TicketPriorities {

    /** 允许的 priority 取值：P0 最高，P3 最低。 */
    public static final Set<String> ALL = Set.of("P0", "P1", "P2", "P3");

    private TicketPriorities() {
    }
}
