package com.zfjbkc.agent.tool;

import com.alibaba.fastjson2.JSONObject;

/**
 * 本地工具接口。
 *
 * <p>工具在进程内执行，不经过框架；名称进入白名单后才能被模型调用。
 */
public interface Tool {

    /**
     * @return 工具唯一名称（模型 tool 字段必须精确匹配）
     */
    String name();

    /**
     * @return 给 Prompt 看的一句话说明与参数约定
     */
    String description();

    /**
     * 执行工具。
     *
     * @param args 模型给出的参数对象，可能为空
     * @return 成功或失败都封装为可观察文本，供下一轮决策
     */
    ToolResult execute(JSONObject args);
}
