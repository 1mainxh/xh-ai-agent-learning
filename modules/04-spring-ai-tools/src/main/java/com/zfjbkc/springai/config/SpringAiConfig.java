package com.zfjbkc.springai.config;

import com.zfjbkc.springai.tool.DemoTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.nio.file.Path;

/**
 * Week 4 Spring AI 装配：ChatClient 默认挂上演示工具。
 */
@Configuration
public class SpringAiConfig {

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
     * 构建带默认工具的 ChatClient。
     *
     * <p>对比 Week3 手写循环：这里由 Spring AI 在内部完成 tool call 往返。
     *
     * @param builder   Boot 自动配置的 ChatClient.Builder
     * @param demoTools 时间查询 + 文档摘要工具
     * @return ChatClient
     */
    @Bean
    ChatClient chatClient(ChatClient.Builder builder, DemoTools demoTools) {
        return builder
                .defaultSystem("""
                        你是企业助手。需要实时时间或项目文档内容时，必须调用工具，不要编造。
                        回答使用简洁中文。
                        """)
                .defaultTools(demoTools)
                .build();
    }
}
