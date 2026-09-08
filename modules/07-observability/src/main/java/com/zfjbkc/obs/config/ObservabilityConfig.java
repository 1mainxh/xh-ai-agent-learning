package com.zfjbkc.obs.config;

import com.zfjbkc.obs.ChatMetrics;
import com.zfjbkc.obs.SimpleCircuitBreaker;
import com.zfjbkc.obs.tool.DemoTools;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;

import java.nio.file.Path;

/**
 * Week 7 Spring AI 装配：进程内窗口记忆、工具、超时与观测用 Bean。
 *
 * <p>Spring AI 1.0.1 的 {@code spring.ai.openai.*} 无独立 HTTP timeout 属性，
 * 因此通过 {@link RestClientCustomizer} 设置连接/读取超时（默认 10s / 60s）。
 */
@Configuration
public class ObservabilityConfig {

    /**
     * @return 进程内调用计数器
     */
    @Bean
    ChatMetrics chatMetrics() {
        return new ChatMetrics();
    }

    /**
     * @param windowSize           滑动窗口大小
     * @param failureRateThreshold 失败率阈值
     * @param openMillis           开路持续时间
     * @return 教学熔断器
     */
    @Bean
    SimpleCircuitBreaker simpleCircuitBreaker(
            @Value("${observability.circuit-breaker.window-size:20}") int windowSize,
            @Value("${observability.circuit-breaker.failure-rate-threshold:0.5}") double failureRateThreshold,
            @Value("${observability.circuit-breaker.open-millis:30000}") long openMillis) {
        return new SimpleCircuitBreaker(windowSize, failureRateThreshold, openMillis);
    }

    /**
     * 进程内短记忆，窗口 20 条，无 JDBC。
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
     * 基于仓库根目录创建文档工具。
     *
     * @param projectRoot 由环境监听器注入的仓库根
     * @param forceFail   工具强制失败开关
     * @param chatMetrics 工具命中计数
     * @return 工具 Bean
     */
    @Bean
    DemoTools demoTools(@Value("${llm.project-root}") String projectRoot,
                        @Value("${observability.tools.force-fail:false}") boolean forceFail,
                        ChatMetrics chatMetrics) {
        return new DemoTools(Path.of(projectRoot), forceFail, chatMetrics);
    }

    /**
     * 为 Spring AI 使用的 RestClient 设置超时。
     *
     * @param connectMillis 连接超时
     * @param readMillis    读取超时
     * @return RestClient 定制器
     */
    @Bean
    RestClientCustomizer observabilityRestClientCustomizer(
            @Value("${observability.timeout.connect-millis:10000}") int connectMillis,
            @Value("${observability.timeout.read-millis:60000}") int readMillis) {
        return builder -> {
            SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
            factory.setConnectTimeout(connectMillis);
            factory.setReadTimeout(readMillis);
            builder.requestFactory(factory);
        };
    }

    /**
     * 构建带默认记忆 Advisor 与工具的 ChatClient。
     *
     * @param builder       Boot 自动配置的 ChatClient.Builder
     * @param memoryAdvisor 会话记忆 Advisor
     * @param demoTools     时间查询 + 文档摘要 + 演练失败探针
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
