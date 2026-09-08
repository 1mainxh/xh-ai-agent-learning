package com.zfjbkc.obs.web;

/**
 * 面向用户的降级话术常量；异常细节只进服务端日志，不回写响应体。
 */
public final class DegradeMessages {

    private DegradeMessages() {
    }

    /** 工具失败（含 {@code observability.tools.force-fail} 演练）。 */
    public static final String TOOL_FAILURE =
            "暂时无法完成该工具操作，请稍后重试。如需排查请反馈 traceId。";

    /** 模型 HTTP 调用超时。 */
    public static final String MODEL_TIMEOUT = "模型响应超时，请稍后重试。";

    /** 教学熔断开路。 */
    public static final String CIRCUIT_OPEN = "服务暂时繁忙（保护中），请稍后重试。";

    /** 其它 ChatClient / 模型调用失败。 */
    public static final String MODEL_FAILURE = "助手暂时不可用，请稍后重试。";
}
