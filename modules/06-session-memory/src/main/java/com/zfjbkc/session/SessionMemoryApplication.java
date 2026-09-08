package com.zfjbkc.session;

import org.springframework.ai.model.chat.memory.repository.jdbc.autoconfigure.JdbcChatMemoryRepositoryAutoConfiguration;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;

/**
 * Week 6 启动类：Spring AI ChatClient + 会话级 ChatMemory。
 *
 * <p>排除 DataSource 与 JDBC ChatMemory 自动配置：H2 在 classpath 上时，file 模式不得被强制创建库或第二套 Repository。
 *
 * <pre>
 * mvn -s .mvn/local-settings.xml -pl modules/06-session-memory -am install -DskipTests
 * mvn -s .mvn/local-settings.xml -pl modules/06-session-memory spring-boot:run
 * </pre>
 */
@SpringBootApplication(exclude = {
        DataSourceAutoConfiguration.class,
        JdbcChatMemoryRepositoryAutoConfiguration.class
})
public class SessionMemoryApplication {

    public static void main(String[] args) {
        SpringApplication application = new SpringApplication(SessionMemoryApplication.class);
        application.addListeners(new LlmSettingsEnvironmentListener());
        application.run(args);
    }
}
