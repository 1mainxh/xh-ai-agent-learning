package com.zfjbkc.lc4j;

import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;

/**
 * LangChain4j AiServices 助手接口（对照 Spring AI {@code ChatClient}）。
 */
public interface Assistant {

    /**
     * 与用户对话；需要时由框架自动调用已注册工具。
     *
     * @param userMessage 用户输入
     * @return 模型最终文本答复
     */
    @SystemMessage("""
            你是企业助手。需要实时时间或项目文档内容时，必须调用工具，不要编造。
            回答使用简洁中文。
            """)
    String chat(@UserMessage String userMessage);
}
