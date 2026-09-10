package com.zfjbkc.rag;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Week 8 启动类：文档切分、Embedding、SimpleVectorStore 与最小 RAG Chat。
 *
 * <pre>
 * mvn -s .mvn/local-settings.xml -pl modules/08-rag-basics -am install -DskipTests
 * mvn -s .mvn/local-settings.xml -pl modules/08-rag-basics spring-boot:run
 * </pre>
 */
@SpringBootApplication
public class RagApplication {

    public static void main(String[] args) {
        SpringApplication application = new SpringApplication(RagApplication.class);
        application.addListeners(new LlmSettingsEnvironmentListener());
        application.run(args);
    }
}
