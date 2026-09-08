# 会话记忆（Week 6）

> 验收：同 session 多轮可引用；换 session 不串话；能说清短记忆 vs 长记忆与摘要取舍。

## 短记忆 vs 长记忆

| 类型 | 机制 | 本仓库实现 | 适用 |
|------|------|------------|------|
| **短记忆** | 滑动窗口，保留最近 N 条消息 | `MessageWindowChatMemory`，`maxMessages=20` | 多轮追问、上下文连贯 |
| **长记忆** | 摘要压缩 / Redis / DB 持久化 | 已做 **持久化 Repository**（file/jdbc 可切换）；摘要压缩仍未做 | 跨会话、超长对话、重启不丢 |

短记忆实现简单、延迟低，但窗口外信息会被丢弃；长记忆可跨进程/跨天保留，但引入存储成本、摘要失真与一致性维护。

## 摘要压缩：为何本周不做

| 收益 | 代价 |
|------|------|
| 窗口外信息以摘要形式保留 | 额外 LLM 调用（成本 + 延迟） |
| 理论上可撑更长对话 | 摘要可能丢细节或产生幻觉 |
| | 需定义触发时机（条数/ token 阈值）与合并策略 |

Week 6 优先验证 **session 隔离 + 窗口内多轮引用**；摘要压缩留给后续迭代。持久化 Repository（file/jdbc）已落地，重启后同 `sessionId` 可恢复窗口内历史。

## 持久化扩展（C / A 两套 Repository）

在保留 `MessageWindowChatMemory`（窗口 20）与 `/api/chat` 契约的前提下，仅 **Repository 层**可切换：

```text
ChatController (不变)
  → ChatClient + MessageChatMemoryAdvisor (不变)
    → MessageWindowChatMemory (maxMessages=20)
      → ChatMemoryRepository  ← 配置切换
           ├─ C: FileJsonChatMemoryRepository
           └─ A: JdbcChatMemoryRepository (H2 文件库)
```

### C vs A 对照

| 维度 | C — File JSON | A — JDBC (H2) |
|------|---------------|---------------|
| 实现类 | `FileJsonChatMemoryRepository` | 官方 `JdbcChatMemoryRepository` |
| 存储形态 | `{directory}/{conversationId}.json` | 表 `SPRING_AI_CHAT_MEMORY` |
| 默认目录/库 | `data/session-memory/` | `data/session-memory-h2/`（H2 file URL） |
| 依赖 | 无额外 DB 依赖 | `spring-boot-starter-jdbc` + H2 runtime |
| sessionId 约束 | 文件名 sanitize（`[a-zA-Z0-9._-]+`） | DB 列 `conversation_id VARCHAR(36)` |
| 切换键 | `session.memory.store=file`（默认） | `session.memory.store=jdbc` |

### 配置键

```yaml
session:
  memory:
    store: file          # file | jdbc
    file:
      directory: data/session-memory
    jdbc:
      url: jdbc:h2:file:./data/session-memory-h2/mem;DB_CLOSE_DELAY=-1;AUTO_SERVER=FALSE
      username: sa
      password: ""
```

- **切换方式**：改 yml、环境变量或 `--session.memory.store=jdbc`；**无需改 Controller / Advisor / Tools 等业务 Java**。
- **装配**：`ChatMemoryStoreConfig` 用 `@ConditionalOnProperty`，同一时刻只有一个 `ChatMemoryRepository` Bean。
- **DataSource 隔离**：H2 在 classpath 会触发嵌入式 DataSource 自动配置 → 启动类 exclude `DataSourceAutoConfiguration` 与 `JdbcChatMemoryRepositoryAutoConfiguration`；仅 jdbc 模式在 `JdbcStoreConfiguration` 手建 DataSource。

### 与短记忆窗口的关系

| 层 | 职责 |
|----|------|
| **Repository**（file/jdbc） | 跨进程持久化：重启后仍可读回该 `sessionId` 的历史消息 |
| **MessageWindowChatMemory** | 运行时短记忆：LLM 上下文只保留最近 **20 条**；持久化层可能存更多，但窗口会裁剪后再喂模型 |

持久化 ≠ 长记忆摘要：本周只是把窗口内的消息落盘/落库，未做 token 超阈后的摘要压缩。

### Spring AI 1.0.1 + H2 的学习笔记

1. **无 H2 dialect**：1.0.1 没有 `schema-h2.sql` / H2 dialect；jdbc 模式使用 `HsqldbChatMemoryRepositoryDialect` + 官方 `schema-hsqldb.sql` 对 H2 驱动建表（H2 兼容 `LONGVARCHAR`）。
2. **预期 WARN**：builder 探测 H2 URL 可能报 dialect 不匹配——显式指定 HSQL 方言后行为正确。
3. **`initialize-schema` 无效**：yml 中 `spring.ai.chat.memory.repository.jdbc.initialize-schema: embedded` 因自动配置被 exclude 而不生效；建表由 `JdbcStoreConfiguration.initializeH2Schema()` 执行。
4. **`conversation_id VARCHAR(36)`**：JDBC schema 限制会话 ID 长度；file 模式不受 SQL 列长约束（但仍受文件名 sanitize 规则限制）。

## sessionId 与 `CONVERSATION_ID` 隔离

- API 请求体带 `sessionId`；Controller 校验非空，否则 400。
- 调用链：`.advisors(a -> a.param(ChatMemory.CONVERSATION_ID, sessionId))`。
- `MessageWindowChatMemory` 按 `conversationId` 分桶存消息；不同 `sessionId` 互不读写。
- 响应回写同一 `sessionId`，便于客户端关联多轮。

## Spring AI vs LangChain4j（Memory 一行对照）

| 概念 | Spring AI（W6 主线） | LangChain4j（概念对照） |
|------|----------------------|-------------------------|
| 短记忆 | `MessageWindowChatMemory` + `MessageChatMemoryAdvisor` | `MessageWindowChatMemory` + `ChatMemoryProvider` |

两者都是「按会话 ID 分桶 + 滑动窗口」；Spring AI 通过 Advisor 挂到 `ChatClient`，LangChain4j 通过 `AiServices` 的 memory 参数注入。

## 模块与命令

| 项 | 说明 |
|----|------|
| 模块 | `modules/06-session-memory` |
| 端口 | **8086** |
| 端点 | `POST /api/chat` |
| 包前缀 | `com.zfjbkc.session` |

```bash
mvn -s .mvn/local-settings.xml -pl modules/06-session-memory -am test
mvn -s .mvn/local-settings.xml -pl modules/06-session-memory -am install -DskipTests
mvn -s .mvn/local-settings.xml -pl modules/06-session-memory spring-boot:run
```

## 验收 curl

### 同 session 多轮（应能记住名字）

```bash
curl -s http://localhost:8086/api/chat \
  -H 'Content-Type: application/json' \
  -d '{"sessionId":"s1","message":"我叫小明"}'

curl -s http://localhost:8086/api/chat \
  -H 'Content-Type: application/json' \
  -d '{"sessionId":"s1","message":"我刚才说我叫什么？"}'

curl -s http://localhost:8086/api/chat \
  -H 'Content-Type: application/json' \
  -d '{"sessionId":"s1","message":"再用一句话介绍我"}'
```

### 跨 session（不应串话）

```bash
curl -s http://localhost:8086/api/chat \
  -H 'Content-Type: application/json' \
  -d '{"sessionId":"s2","message":"我叫什么？"}'
```

`s2` 不应答出「小明」。空白 `sessionId` / `message` 返回 400。
