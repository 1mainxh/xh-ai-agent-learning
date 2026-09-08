# Week 6 Memory Persistence (File + JDBC) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 在 `06-session-memory` 中同时实现 File JSON 与 JDBC(H2) 两套 `ChatMemoryRepository`，用 `session.memory.store=file|jdbc` 切换，默认 `file`。

**Architecture:** 排除 Boot 默认 DataSource / JDBC Memory 自动配置，避免 H2 在 classpath 上干扰 file 模式；手写条件装配两个 Repository；`MessageWindowChatMemory` 注入当前激活的 Repository。Controller / Advisor / Tools 不变。

**Tech Stack:** Spring Boot 3.4.5、Spring AI 1.0.1、`spring-ai-starter-model-chat-memory-repository-jdbc`、H2、Fastjson2（已有于 `01-hello-llm` 传递或直接依赖）、JUnit 5。

## Global Constraints

- 规格：`docs/superpowers/specs/2026-09-08-week6-memory-persistence-design.md`
- 配置键：`session.memory.store=file|jdbc`（默认 `file`）；文件目录 `session.memory.file.directory`
- 窗口仍 20；API / sessionId 不变
- `.gitignore` 忽略 `data/session-memory/`、`data/session-memory-h2/`
- 中文 Javadoc；`mvn -s .mvn/local-settings.xml -pl modules/06-session-memory -am test`
- **两套 Repository 源码都保留**；用 `@ConditionalOnProperty` 切换运行时 Bean

## File Structure

| 路径 | 职责 |
|------|------|
| `.../memory/SessionMemoryProperties.java` | 绑定配置 |
| `.../memory/SessionMessageCodec.java` | Message ↔ JSON |
| `.../memory/FileJsonChatMemoryRepository.java` | C：文件仓库 |
| `.../memory/ChatMemoryStoreConfig.java` | 条件装配 File/JDBC + ChatMemory |
| `SessionMemoryApplication.java` | exclude DataSource + JDBC Memory 自动配置 |
| `SessionMemoryConfig.java` | 去掉本地 `chatMemory()` Bean（改由 StoreConfig 提供） |
| `application.yml` | 默认 file + 属性说明 |
| 测试 + README + w06 笔记小节 + `.gitignore` | |

---

### Task 1: File JSON 仓库（C）+ Codec（TDD）

**Files:**
- Create: `modules/06-session-memory/src/main/java/com/zfjbkc/session/memory/SessionMemoryProperties.java`
- Create: `modules/06-session-memory/src/main/java/com/zfjbkc/session/memory/SessionMessageCodec.java`
- Create: `modules/06-session-memory/src/main/java/com/zfjbkc/session/memory/FileJsonChatMemoryRepository.java`
- Create: `modules/06-session-memory/src/test/java/com/zfjbkc/session/memory/SessionMessageCodecTest.java`
- Create: `modules/06-session-memory/src/test/java/com/zfjbkc/session/memory/FileJsonChatMemoryRepositoryTest.java`
- Modify: `modules/06-session-memory/pom.xml`（若需显式 `fastjson2`）
- Modify: `.gitignore`

**Interfaces:**
- Produces: `SessionMessageCodec.toJson(List<Message>)` / `fromJson(String)`；`FileJsonChatMemoryRepository` 实现 `ChatMemoryRepository`

- [ ] **Step 1: `.gitignore` 增加**

```text
data/session-memory/
data/session-memory-h2/
```

- [ ] **Step 2: 写失败的 Codec + File 仓库测试**

Codec：UserMessage + AssistantMessage 往返后 `getText()` / `getMessageType()` 一致。

File 仓库（`@TempDir`）：

1. `saveAll` 后同实例 `get` 可读  
2. **新实例**指向同一目录可读（序列化落盘）  
3. 不同 conversationId 不串  
4. `../evil` 类 id 应抛 `IllegalArgumentException` 或拒绝写入目录外  

- [ ] **Step 3: 实现 Properties / Codec / FileJsonChatMemoryRepository**

`SessionMemoryProperties`：

```java
@ConfigurationProperties(prefix = "session.memory")
public class SessionMemoryProperties {
    private String store = "file"; // file | jdbc
    private final File file = new File();
    private final Jdbc jdbc = new Jdbc();
    // getters/setters; File.directory 默认 "data/session-memory"
    // Jdbc.url 默认 "jdbc:h2:file:./data/session-memory-h2/mem;DB_CLOSE_DELAY=-1"
}
```

`SessionMessageCodec`：JSON 数组，元素含 `type`（USER/ASSISTANT/SYSTEM）与 `text`；未知 type 抛清晰异常。使用 Fastjson2。

`FileJsonChatMemoryRepository`：

- 构造：`Path rootDir`  
- `sanitize(conversationId)`：仅 `[a-zA-Z0-9._-]+`，否则拒绝  
- `saveAll`：写 `*.json.tmp` 再 `Files.move(REPLACE_EXISTING)`  
- 实现四个接口方法  

- [ ] **Step 4: 跑测通过**

```bash
mvn -s .mvn/local-settings.xml -pl modules/06-session-memory -am test -Dtest=SessionMessageCodecTest,FileJsonChatMemoryRepositoryTest
```

- [ ] **Step 5: Commit**

```bash
git commit -m "$(cat <<'EOF'
Add file-backed JSON ChatMemoryRepository for session persistence.

EOF
)"
```

---

### Task 2: 条件装配 + JDBC(H2)（A）+ 接入 ChatMemory

**Files:**
- Modify: `modules/06-session-memory/pom.xml`（jdbc starter、h2）
- Modify: `SessionMemoryApplication.java`（exclude 自动配置）
- Modify: `SessionMemoryConfig.java`（删除 `chatMemory` Bean）
- Create: `ChatMemoryStoreConfig.java`
- Modify: `application.yml`
- Create: `modules/06-session-memory/src/test/java/com/zfjbkc/session/memory/JdbcChatMemoryRepositoryIT.java`
- 现有 `ChatMemoryIsolationTest` 仍测 `MessageWindowChatMemory` 默认内存即可，或改为注入 file repo——保持简单不破坏即可

**Interfaces:**
- Produces: 唯一 `ChatMemoryRepository` + `ChatMemory` Bean；jdbc 模式下 H2 DataSource

- [ ] **Step 1: POM 增加依赖**（版本由 BOM 管理）

```xml
<dependency>
    <groupId>org.springframework.ai</groupId>
    <artifactId>spring-ai-starter-model-chat-memory-repository-jdbc</artifactId>
</dependency>
<dependency>
    <groupId>com.h2database</groupId>
    <artifactId>h2</artifactId>
    <scope>runtime</scope>
</dependency>
<dependency>
    <groupId>com.alibaba.fastjson2</groupId>
    <artifactId>fastjson2</artifactId>
</dependency>
```

（`spring-boot-starter-jdbc` 通常由上述 starter 传递；若未传递则显式加入。）

- [ ] **Step 2: Application exclude**

```java
@SpringBootApplication(exclude = {
        DataSourceAutoConfiguration.class
        // 若编译期可见则同时 exclude JdbcChatMemoryRepositoryAutoConfiguration
})
```

若 JDBC Memory 自动配置类名需运行时确认，可用 `excludeName` 字符串，避免找不到类时编译失败；目标是 **file 模式不出现第二套 Repository / 不强制 DataSource**。

- [ ] **Step 3: `ChatMemoryStoreConfig`**

```java
@Configuration
@EnableConfigurationProperties(SessionMemoryProperties.class)
public class ChatMemoryStoreConfig {

    @Bean
    ChatMemory chatMemory(ChatMemoryRepository chatMemoryRepository) {
        return MessageWindowChatMemory.builder()
                .chatMemoryRepository(chatMemoryRepository)
                .maxMessages(20)
                .build();
    }

    @Configuration
    @ConditionalOnProperty(name = "session.memory.store", havingValue = "file", matchIfMissing = true)
    static class FileStoreConfiguration {
        @Bean
        ChatMemoryRepository chatMemoryRepository(SessionMemoryProperties props,
                @Value("${llm.project-root:}") String projectRoot) {
            Path dir = resolveDir(props.getFile().getDirectory(), projectRoot);
            return new FileJsonChatMemoryRepository(dir);
        }
    }

    @Configuration
    @ConditionalOnProperty(name = "session.memory.store", havingValue = "jdbc")
    static class JdbcStoreConfiguration {
        @Bean
        DataSource dataSource(SessionMemoryProperties props) {
            return DataSourceBuilder.create()
                    .url(props.getJdbc().getUrl())
                    .username(props.getJdbc().getUsername())
                    .password(props.getJdbc().getPassword())
                    .driverClassName("org.h2.Driver")
                    .build();
        }

        @Bean
        ChatMemoryRepository chatMemoryRepository(DataSource dataSource) {
            // 按 1.0.1 API：JdbcChatMemoryRepository.builder()...
            // schema：embedded H2 默认 initialize-schema=embedded；若表缺失设
            // spring.ai.chat.memory.repository.jdbc.initialize-schema=always
            return JdbcChatMemoryRepository.builder()
                    .jdbcTemplate(new JdbcTemplate(dataSource))
                    .build();
        }
    }
}
```

实现时对照 `JdbcChatMemoryRepository.builder()` 实际方法（`jdbcTemplate` / `dataSource` / dialect）。若自动 schema 不跑，在 jdbc 配置类里执行官方 schema SQL 或设 `initialize-schema=always`。

- [ ] **Step 4: 从 `SessionMemoryConfig` 删除 `chatMemory()` Bean**，保留 Advisor（注入 `ChatMemory`）。

- [ ] **Step 5: `application.yml`**

```yaml
session:
  memory:
    store: file
    file:
      directory: data/session-memory
    jdbc:
      url: jdbc:h2:file:./data/session-memory-h2/mem;DB_CLOSE_DELAY=-1;AUTO_SERVER=FALSE
      username: sa
      password: ""

spring:
  ai:
    chat:
      memory:
        repository:
          jdbc:
            initialize-schema: embedded
```

- [ ] **Step 6: JDBC IT**

`@SpringBootTest` + `@TestPropertySource(properties = "session.memory.store=jdbc")` + 临时 H2 mem URL；或纯单测直接 `JdbcChatMemoryRepository` + `jdbc:h2:mem:test;DB_CLOSE_DELAY=-1`。断言同/跨 conversation。

- [ ] **Step 7: 全模块测试**

```bash
mvn -s .mvn/local-settings.xml -pl modules/06-session-memory -am test
```

Expected: BUILD SUCCESS。

- [ ] **Step 8: Commit**

```bash
git commit -m "$(cat <<'EOF'
Wire switchable file/JDBC ChatMemory stores for Week 6 sessions.

EOF
)"
```

---

### Task 3: 文档

**Files:**
- Modify: `modules/06-session-memory/README.md`
- Modify: `doc/notes/w06-session-memory.md`

- [ ] **Step 1: README** 增加切换说明（`store=file|jdbc`）、数据目录、示例

- [ ] **Step 2: 笔记** 增加「持久化扩展」：C vs A 表、配置键、与短记忆窗口关系

- [ ] **Step 3: Commit**

```bash
git commit -m "$(cat <<'EOF'
Document switchable session memory persistence backends.

EOF
)"
```

---

## Spec coverage

| 规格项 | Task |
|--------|------|
| File JSON Repository | 1 |
| JDBC H2 Repository | 2 |
| 配置切换、两套代码保留 | 2 |
| 测试读写/隔离 | 1–2 |
| gitignore + 文档 | 1、3 |
| 上层 API 不变 | 2（不改 Controller） |

## 风险与处理

- H2 在 classpath 触发嵌入式 DataSource → **exclude `DataSourceAutoConfiguration`**，jdbc 模式手建 DataSource。  
- Spring AI JDBC 自动配置抢 Bean → exclude 或不用自动配置、手写 `JdbcChatMemoryRepository`。  
- `JdbcChatMemoryRepository.builder` API 以 1.0.1 源码为准，实现时打开 jar 核对。
