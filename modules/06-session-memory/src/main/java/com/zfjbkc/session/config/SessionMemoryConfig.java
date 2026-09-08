package com.zfjbkc.session.config;

import com.zfjbkc.session.tool.DemoTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.nio.file.Path;

/**
 * Week 6 Spring AI 装配：ChatClient 默认挂上会话记忆与演示工具。
 */
@Configuration
public class SessionMemoryConfig {

    /**
     * 进程内滑动窗口记忆，按 conversationId（即 sessionId）隔离。
     *
     * @return 最多保留 20 条消息的 ChatMemory
     */
    @Bean
    ChatMemory chatMemory() {
        return MessageWindowChatMemory.builder().maxMessages(20).build();
    }

    /**
     * 把 ChatMemory 接到 ChatClient 调用链上。
     *
     * @param chatMemory 会话记忆仓库
     * @return Memory Advisor
     */
    @Bean
    MessageChatMemoryAdvisor messageChatMemoryAdvisor(ChatMemory chatMemory) {
        return MessageChatMemoryAdvisor.builder(chatMemory).build();
    }

    /**
     * 基于仓库根目录创建文档工具，保证 {@code readDoc} 只能读 {@code doc/}。
     *
     * @param projectRoot 由环境监听器注入的仓库根
     * @return 工具 Bean
     */
    @Bean
    DemoTools demoTools(@Value("${llm.project-root}") String projectRoot) {
        return new DemoTools(Path.of(projectRoot));
    }

    /**
     * 构建带默认记忆 Advisor 与工具的 ChatClient。
     *
     * <p>同一 sessionId 的多轮对话会写入 {@link ChatMemory}，换 session 不串话。
     *
     * @param builder       Boot 自动配置的 ChatClient.Builder
     * @param memoryAdvisor 会话记忆 Advisor
     * @param demoTools     时间查询 + 文档摘要工具
     * @return ChatClient
     */
    @Bean
    ChatClient chatClient(ChatClient.Builder builder,
                          MessageChatMemoryAdvisor memoryAdvisor,
                          DemoTools demoTools) {
        return builder
                .defaultSystem("""
                        你是企业助手。需要实时时间或项目文档内容时，必须调用工具，不要编造。
                        回答使用简洁中文。记住同一会话中用户已告知的信息。
                        """)
                .defaultAdvisors(memoryAdvisor)
                .defaultTools(demoTools)
                .build();
    }
}
