package com.zfjbkc.obs;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Week 7 启动类：Spring AI ChatClient + 进程内记忆 + 可观测与降级。
 *
 * <pre>
 * mvn -s .mvn/local-settings.xml -pl modules/07-observability -am install -DskipTests
 * mvn -s .mvn/local-settings.xml -pl modules/07-observability spring-boot:run
 * </pre>
 */
@SpringBootApplication
public class ObservabilityApplication {

    public static void main(String[] args) {
        SpringApplication application = new SpringApplication(ObservabilityApplication.class);
        application.addListeners(new LlmSettingsEnvironmentListener());
        application.run(args);
    }
}
