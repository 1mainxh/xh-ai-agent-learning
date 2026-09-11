package com.zfjbkc.ragq;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Week 9 启动类：Hybrid / 本地 Rerank / 拒答与评测对照。
 *
 * <pre>
 * mvn -s .mvn/local-settings.xml -pl modules/09-rag-quality -am install -DskipTests
 * mvn -s .mvn/local-settings.xml -pl modules/09-rag-quality spring-boot:run
 * </pre>
 */
@SpringBootApplication
public class RagQualityApplication {

    public static void main(String[] args) {
        SpringApplication application = new SpringApplication(RagQualityApplication.class);
        application.addListeners(new LlmSettingsEnvironmentListener());
        application.run(args);
    }
}
