package com.zfjbkc.springai;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Week 4 启动类：Spring AI ChatClient + Tool Calling 演示。
 *
 * <pre>
 * mvn -s .mvn/local-settings.xml -pl modules/04-spring-ai-tools -am install -DskipTests
 * mvn -s .mvn/local-settings.xml -pl modules/04-spring-ai-tools spring-boot:run
 * </pre>
 */
@SpringBootApplication
public class SpringAiToolsApplication {

    public static void main(String[] args) {
        SpringApplication application = new SpringApplication(SpringAiToolsApplication.class);
        application.addListeners(new LlmSettingsEnvironmentListener());
        application.run(args);
    }
}
