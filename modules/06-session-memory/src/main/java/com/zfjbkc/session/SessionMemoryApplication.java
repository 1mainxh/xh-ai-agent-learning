package com.zfjbkc.session;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Week 6 启动类：Spring AI ChatClient + 会话级 ChatMemory。
 *
 * <pre>
 * mvn -s .mvn/local-settings.xml -pl modules/06-session-memory -am install -DskipTests
 * mvn -s .mvn/local-settings.xml -pl modules/06-session-memory spring-boot:run
 * </pre>
 */
@SpringBootApplication
public class SessionMemoryApplication {

    public static void main(String[] args) {
        SpringApplication application = new SpringApplication(SessionMemoryApplication.class);
        application.addListeners(new LlmSettingsEnvironmentListener());
        application.run(args);
    }
}
