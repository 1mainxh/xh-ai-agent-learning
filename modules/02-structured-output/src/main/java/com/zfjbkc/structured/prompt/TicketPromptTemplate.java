package com.zfjbkc.structured.prompt;

import com.zfjbkc.hello.model.ChatMessage;
import com.zfjbkc.structured.model.TicketCategories;
import com.zfjbkc.structured.model.TicketPriorities;

import java.util.ArrayList;
import java.util.List;

/**
 * 工单分类 Prompt 模板。
 *
 * <p>把 Prompt 当作可测试契约：角色约束 + few-shot + 严格 JSON 字段要求。
 * 结构化抽取任务明确禁止思维链，降低「解释文字破坏 JSON」的概率。
 */
public final class TicketPromptTemplate {

    private TicketPromptTemplate() {
    }

    /**
     * 构建首轮分类对话消息（无校验错误回灌）。
     *
     * @param ticketText 原始工单文本
     * @return 发给模型的 messages
     */
    public static List<ChatMessage> build(String ticketText) {
        return build(ticketText, null);
    }

    /**
     * 构建分类对话消息；若提供校验错误，会回灌要求模型修正。
     *
     * @param ticketText      原始工单文本
     * @param validationError 上一轮校验失败原因；首轮传 {@code null}
     * @return 发给模型的 messages（含 system、few-shot、当前任务）
     */
    public static List<ChatMessage> build(String ticketText, String validationError) {
        List<ChatMessage> messages = new ArrayList<>();
        messages.add(ChatMessage.system(systemPrompt()));
        // few-shot：用真实风格样例锚定格式与口径，比只写规则更稳
        messages.add(ChatMessage.user("""
                示例输入：支付页面点确认后提示扣款失败，但余额已减少。
                示例输出：
                {"category":"BILLING","priority":"P1","summary":"扣款失败但余额已扣","confidence":0.92}
                """.stripIndent()));
        messages.add(ChatMessage.assistant("""
                {"category":"BILLING","priority":"P1","summary":"扣款失败但余额已扣","confidence":0.92}
                """.strip()));
        messages.add(ChatMessage.user("""
                示例输入：希望增加按部门导出报表的功能。
                示例输出：
                {"category":"FEATURE","priority":"P3","summary":"希望支持按部门导出报表","confidence":0.9}
                """.stripIndent()));
        messages.add(ChatMessage.assistant("""
                {"category":"FEATURE","priority":"P3","summary":"希望支持按部门导出报表","confidence":0.9}
                """.strip()));

        StringBuilder user = new StringBuilder();
        user.append("请分类以下工单，只输出 JSON：\n").append(ticketText.trim());
        if (validationError != null && !validationError.isBlank()) {
            // 把本地校验错误写成下一轮约束，比盲目重抽更有效
            user.append("\n\n上次输出未通过校验：").append(validationError)
                    .append("\n请修正后重新只输出合法 JSON。");
        }
        messages.add(ChatMessage.user(user.toString()));
        return messages;
    }

    /**
     * 系统提示：固化字段契约与禁止项。
     */
    private static String systemPrompt() {
        return """
                你是企业内部工单分类器。把用户文本分类为结构化 JSON。
                必须遵守：
                1) 只输出一个 JSON 对象，不要 Markdown，不要解释
                2) 字段：category, priority, summary, confidence
                3) category 只能是：%s
                4) priority 只能是：%s
                5) summary 用一句中文概括问题
                6) confidence 为 0 到 1 的小数
                不要使用思维链；直接给出最终 JSON。
                """.formatted(TicketCategories.ALL, TicketPriorities.ALL).stripIndent();
    }
}
