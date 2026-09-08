# Week 6 Session Memory Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 新增 `modules/06-session-memory`：Spring Boot + Spring AI `MessageWindowChatMemory` / `MessageChatMemoryAdvisor`，`POST /api/chat` 带 `sessionId`，同会话可多轮引用、跨会话不串话。

**Architecture:** 复用 W4 的配置桥接与 DemoTools 模式；`ChatClient` 挂默认 Memory Advisor + Tools；每次请求通过 `ChatMemory.CONVERSATION_ID` 传入 `sessionId`。存储为默认 `InMemoryChatMemoryRepository`（窗口 20）。

**Tech Stack:** Java 17、Spring Boot 3.4.5、Spring AI 1.0.1、JUnit 5、MockMvc。

## Global Constraints

- Java 17；公共 API **中文 Javadoc**
- 配置仅 `config/llm-settings.json`；构建 `mvn -s .mvn/local-settings.xml ...`
- 工具对齐 W4：`getCurrentDateTime`、`readDoc`（`doc/`，截断 800）
- 端口 **8086**；`sessionId` + `message` 均必填
- **不做**：Redis/JDBC、RAG、改 W4、LangChain4j Memory 模块、Spring AI 2.0
- 规格：`docs/superpowers/specs/2026-09-08-week6-session-memory-design.md`
- Spring AI 1.0.1 API：`MessageWindowChatMemory.builder().maxMessages(20).build()`；`MessageChatMemoryAdvisor.builder(chatMemory).build()`；`ChatMemory.CONVERSATION_ID`（值为 `"chat_memory_conversation_id"`）

## File Structure

| 路径 | 职责 |
|------|------|
| `pom.xml` | 注册 `modules/06-session-memory` |
| `modules/06-session-memory/pom.xml` | Boot + Spring AI 依赖 |
| `.../SessionMemoryApplication.java` | 启动 + 注册监听器 |
| `.../LlmSettingsEnvironmentListener.java` | 注入 openai 配置与 project-root |
| `.../config/SessionMemoryConfig.java` | ChatMemory / Advisor / Tools / ChatClient |
| `.../tool/DemoTools.java` | 两工具（对齐 W4） |
| `.../web/ChatRequest.java` | `sessionId` + `message` |
| `.../web/ChatResponse.java` | `sessionId` + `answer` |
| `.../web/ChatController.java` | 校验 + CONVERSATION_ID 透传 |
| `.../application.yml` | port 8086 |
| 测试 + README + `doc/notes/w06-*.md` + 记忆回写 | 验收与文档 |

---

### Task 1: Maven 脚手架 + DemoTools + Memory 隔离单测（TDD）

**Files:**
- Modify: `pom.xml`
- Create: `modules/06-session-memory/pom.xml`
- Create: `modules/06-session-memory/src/main/java/com/zfjbkc/session/tool/DemoTools.java`
- Create: `modules/06-session-memory/src/test/java/com/zfjbkc/session/tool/DemoToolsTest.java`
- Create: `modules/06-session-memory/src/test/java/com/zfjbkc/session/memory/ChatMemoryIsolationTest.java`

**Interfaces:**
- Consumes: 无
- Produces: `DemoTools(Path projectRoot)`；`getCurrentDateTime` / `readDoc`；可测的 `MessageWindowChatMemory` 行为约定

- [ ] **Step 1: 父 POM 注册模块**

在根 `pom.xml` `<modules>` 增加：

```xml
<module>modules/06-session-memory</module>
```

- [ ] **Step 2: 创建模块 `pom.xml`**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>com.zfjbkc</groupId>
        <artifactId>ai-agent-learing</artifactId>
        <version>1.0</version>
        <relativePath>../../pom.xml</relativePath>
    </parent>

    <artifactId>06-session-memory</artifactId>
    <name>06-session-memory</name>
    <description>Week 6: Spring AI session ChatMemory with sessionId</description>

    <dependencies>
        <dependency>
            <groupId>com.zfjbkc</groupId>
            <artifactId>01-hello-llm</artifactId>
            <version>${project.version}</version>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.ai</groupId>
            <artifactId>spring-ai-starter-model-openai</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-compiler-plugin</artifactId>
            </plugin>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-surefire-plugin</artifactId>
            </plugin>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
                <version>${spring-boot.version}</version>
                <executions>
                    <execution>
                        <goals>
                            <goal>repackage</goal>
                        </goals>
                    </execution>
                </executions>
            </plugin>
        </plugins>
    </build>
</project>
```

- [ ] **Step 3: 写失败单测 `DemoToolsTest` + `ChatMemoryIsolationTest`**

`DemoToolsTest`：对齐 W4/W5（合法读文件、路径越界、空 path、非法时区、格式化时间）。

`ChatMemoryIsolationTest.java`：

```java
package com.zfjbkc.session.memory;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.UserMessage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChatMemoryIsolationTest {

    @Test
    void sameConversation_accumulatesMessages() {
        ChatMemory memory = MessageWindowChatMemory.builder().maxMessages(20).build();
        memory.add("s1", new UserMessage("我叫小明"));
        memory.add("s1", new AssistantMessage("你好，小明"));
        memory.add("s1", new UserMessage("我叫什么？"));

        assertEquals(3, memory.get("s1").size());
        assertTrue(memory.get("s1").get(0).getText().contains("小明"));
    }

    @Test
    void differentConversations_doNotLeak() {
        ChatMemory memory = MessageWindowChatMemory.builder().maxMessages(20).build();
        memory.add("s1", new UserMessage("秘密是苹果"));
        memory.add("s2", new UserMessage("秘密是香蕉"));

        assertEquals(1, memory.get("s1").size());
        assertTrue(memory.get("s1").get(0).getText().contains("苹果"));
        assertTrue(memory.get("s2").get(0).getText().contains("香蕉"));
        assertEquals(0, memory.get("s3").size());
    }
}
```

- [ ] **Step 4: 运行确认失败**

```bash
mvn -s .mvn/local-settings.xml -pl modules/06-session-memory -am test
```

Expected: 找不到 `DemoTools` 或测试失败。

- [ ] **Step 5: 实现 `DemoTools`**

复制并适配 W4 `modules/04-spring-ai-tools/.../DemoTools.java`：包名改为 `com.zfjbkc.session.tool`；保留 `@Tool` / `@ToolParam`、日志 `[tool-call]`、路径白名单与截断 800。

- [ ] **Step 6: 再跑测试通过**

```bash
mvn -s .mvn/local-settings.xml -pl modules/06-session-memory -am test
```

Expected: `BUILD SUCCESS`（DemoTools + Memory 隔离通过）。

- [ ] **Step 7: Commit**

```bash
git add pom.xml modules/06-session-memory
git commit -m "$(cat <<'EOF'
Add Week 6 session-memory scaffold with DemoTools and memory isolation tests.

EOF
)"
```

---

### Task 2: Boot 装配 + Chat API（sessionId）

**Files:**
- Create: `modules/06-session-memory/src/main/java/com/zfjbkc/session/SessionMemoryApplication.java`
- Create: `modules/06-session-memory/src/main/java/com/zfjbkc/session/LlmSettingsEnvironmentListener.java`
- Create: `modules/06-session-memory/src/main/java/com/zfjbkc/session/config/SessionMemoryConfig.java`
- Create: `modules/06-session-memory/src/main/java/com/zfjbkc/session/web/ChatRequest.java`
- Create: `modules/06-session-memory/src/main/java/com/zfjbkc/session/web/ChatResponse.java`
- Create: `modules/06-session-memory/src/main/java/com/zfjbkc/session/web/ChatController.java`
- Create: `modules/06-session-memory/src/main/resources/application.yml`
- Create: `modules/06-session-memory/src/test/java/com/zfjbkc/session/web/ChatControllerTest.java`
- Create: `modules/06-session-memory/README.md`

**Interfaces:**
- Consumes: `DemoTools`；`LlmSettingsLoader`
- Produces: `POST /api/chat`；`ChatClient` 带 Memory Advisor；`ChatRequest(sessionId, message)` / `ChatResponse(sessionId, answer)`

- [ ] **Step 1: 写失败的 `ChatControllerTest`**

覆盖：空白 message → 400；空白 sessionId → 400；合法请求 mock ChatClient 返回 answer，且响应含同一 sessionId。

Mock 链需兼容带 advisors 的调用：当实现使用 `.advisors(...)` 时，测试应 stub `ChatClientRequestSpec.advisors(Consumer)` 返回同一 spec（或按实际 API mock）。若 mock 过重，可改为 `@SpringBootTest` + `@MockBean ChatModel`；优先保持 `WebMvcTest`。

最小合法请求体：

```json
{"sessionId":"s1","message":"你好"}
```

- [ ] **Step 2: 运行确认 Controller 测试失败**

```bash
mvn -s .mvn/local-settings.xml -pl modules/06-session-memory -am test -Dtest=ChatControllerTest
```

- [ ] **Step 3: 实现 Listener / Application / yml**

`LlmSettingsEnvironmentListener`：对齐 W4，但 `resolveProjectRoot` 识别目录名 `06-session-memory`。

`application.yml`：

```yaml
server:
  port: 8086

spring:
  application:
    name: 06-session-memory
  ai:
    openai:
      chat:
        options:
          temperature: 0.2

logging:
  level:
    com.zfjbkc.session: INFO
    org.springframework.ai: INFO
```

`SessionMemoryApplication`：`addListeners(new LlmSettingsEnvironmentListener())`。

- [ ] **Step 4: 实现 `SessionMemoryConfig`**

```java
@Bean
ChatMemory chatMemory() {
    return MessageWindowChatMemory.builder().maxMessages(20).build();
}

@Bean
MessageChatMemoryAdvisor messageChatMemoryAdvisor(ChatMemory chatMemory) {
    return MessageChatMemoryAdvisor.builder(chatMemory).build();
}

@Bean
DemoTools demoTools(@Value("${llm.project-root}") String projectRoot) {
    return new DemoTools(Path.of(projectRoot));
}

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
```

包名：`org.springframework.ai.chat.memory.*`、`org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor`。

- [ ] **Step 5: 实现 Request/Response/Controller**

```java
public record ChatRequest(String sessionId, String message) {}
public record ChatResponse(String sessionId, String answer) {}
```

Controller 关键逻辑：

```java
if (!StringUtils.hasText(request.sessionId()) || !StringUtils.hasText(request.message())) {
    return ResponseEntity.badRequest()
            .body(new ChatResponse(
                    request == null ? "" : (request.sessionId() == null ? "" : request.sessionId()),
                    "sessionId and message must not be blank"));
}
String answer = chatClient.prompt()
        .user(request.message())
        .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, request.sessionId().trim()))
        .call()
        .content();
return ResponseEntity.ok(new ChatResponse(request.sessionId().trim(), answer == null ? "" : answer));
```

- [ ] **Step 6: 写 README**（端口 8086、curl 同/跨 session 示例、构建命令）

- [ ] **Step 7: 全模块测试通过**

```bash
mvn -s .mvn/local-settings.xml -pl modules/06-session-memory -am test
```

- [ ] **Step 8: 可选 live**

```bash
mvn -s .mvn/local-settings.xml -pl modules/06-session-memory -am spring-boot:run
# 同 session 三轮；换 session 验证不串话
```

- [ ] **Step 9: Commit**

```bash
git add modules/06-session-memory
git commit -m "$(cat <<'EOF'
Wire Spring AI ChatMemory session API on port 8086.

EOF
)"
```

---

### Task 3: 笔记 + 项目记忆回写

**Files:**
- Create: `doc/notes/w06-session-memory.md`
- Modify: `doc/memory/PROJECT_MEMORY.md`
- Modify: `.cursor/rules/project-memory.mdc`

**Interfaces:**
- Consumes: Task 1–2 已落地行为
- Produces: 概念笔记；进度 Week1–6 ✅ → 下一步 Week7

- [ ] **Step 1: 写 `doc/notes/w06-session-memory.md`**

必须覆盖：

- 短记忆（窗口）vs 长记忆（摘要/外部存储）
- 摘要压缩取舍（为何本周不做）
- `sessionId` / `CONVERSATION_ID` 隔离
- Spring AI Memory vs LangChain4j `MessageWindowChatMemory` 一行对照
- 验收 curl 示例

- [ ] **Step 2: 回写 PROJECT_MEMORY 与 mdc**

- 进度：Week 1–6 ✅；下一步 **Week 7：可观测与失败处理**
- W6 一行：`06-session-memory` — MessageWindowChatMemory + Advisor，`:8086/api/chat` + sessionId
- Week 7 边界快照：日志脱敏、traceId、超时/熔断/降级；不做 RAG

- [ ] **Step 3: Commit**

```bash
git add doc/notes/w06-session-memory.md doc/memory/PROJECT_MEMORY.md .cursor/rules/project-memory.mdc
git commit -m "$(cat <<'EOF'
Document Week 6 session memory and advance project memory to Week 7.

EOF
)"
```

---

## Spec coverage (self-review)

| 规格项 | Task |
|--------|------|
| 新模块 06 + Boot/Spring AI 1.0.1 | 1–2 |
| MessageWindowChatMemory + Advisor | 2 |
| sessionId API + 400 校验 | 2 |
| DemoTools 对齐 W4 | 1 |
| 同/跨 session 测试 | 1（Memory）+ 2（Controller） |
| 笔记 + 记忆回写 | 3 |
| 非目标 | 全局约束 |

## Placeholder / type check

- `ChatMemory.CONVERSATION_ID`、窗口 `20`、端口 `8086` 全程一致。
- 包前缀 `com.zfjbkc.session`。
