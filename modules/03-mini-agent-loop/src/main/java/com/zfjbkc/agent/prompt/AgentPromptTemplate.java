package com.zfjbkc.agent.prompt;

import com.zfjbkc.agent.tool.Tool;
import com.zfjbkc.agent.tool.ToolRegistry;
import com.zfjbkc.hello.model.ChatMessage;

import java.util.ArrayList;
import java.util.List;

/**
 * Agent 决策 Prompt：要求每轮只输出一个动作 JSON。
 */
public final class AgentPromptTemplate {

    private AgentPromptTemplate() {
    }

    /**
     * 构建本轮决策消息。
     *
     * @param goal             用户目标
     * @param registry         可用工具白名单
     * @param transcript       历史观察/动作文本（逐步追加）
     * @param parseError       上一轮动作解析错误；首轮为 null
     * @return messages
     */
    public static List<ChatMessage> build(
            String goal,
            ToolRegistry registry,
            List<String> transcript,
            String parseError
    ) {
        List<ChatMessage> messages = new ArrayList<>();
        messages.add(ChatMessage.system(systemPrompt(registry)));
        StringBuilder user = new StringBuilder();
        user.append("用户目标：\n").append(goal.trim()).append("\n\n");
        if (transcript != null && !transcript.isEmpty()) {
            user.append("到目前为止的轨迹：\n");
            for (String line : transcript) {
                user.append("- ").append(line).append('\n');
            }
            user.append('\n');
        }
        if (parseError != null && !parseError.isBlank()) {
            user.append("上一轮输出未通过动作契约：").append(parseError)
                    .append("\n请修正后重新只输出一个合法 JSON 动作。\n\n");
        }
        user.append("请给出下一步动作 JSON（tool_call 或 final）。");
        messages.add(ChatMessage.user(user.toString()));
        return messages;
    }

    private static String systemPrompt(ToolRegistry registry) {
        StringBuilder tools = new StringBuilder();
        for (Tool tool : registry.all()) {
            tools.append("- ").append(tool.name()).append(": ").append(tool.description()).append('\n');
        }
        return """
                你是一个只能通过结构化动作工作的迷你 Agent。
                每一轮必须只输出一个 JSON 对象，不要 Markdown，不要解释。
                合法动作：
                1) {"type":"tool_call","tool":"<name>","args":{...}}
                2) {"type":"final","answer":"<最终中文回答>"}
                可用工具：
                %s
                规则：
                - 需要外部信息时先 tool_call，再根据观察回答
                - 信息足够时输出 final
                - 不要编造工具结果
                - 不要使用思维链
                """.formatted(tools).stripIndent();
    }
}
