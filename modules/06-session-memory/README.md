# 06-session-memory（Week 6）

Spring Boot + Spring AI：`ChatClient` + 会话级 `ChatMemory`（按 `sessionId` 隔离）。

对照 Week 4 无状态 Tool 调用——本周在同一工具能力上加上多轮记忆。

## 能力

- `MessageWindowChatMemory` + `MessageChatMemoryAdvisor`：同一 `sessionId` 可引用前几轮
- REST：`POST /api/chat`，body `{"sessionId":"...","message":"..."}`，响应回写同一 `sessionId`
- 工具对齐 W4：`getCurrentDateTime`、`readDoc`
- 配置复用：仓库根 `config/llm-settings.json` → `spring.ai.openai.*`

## 技术选型

| 项 | 版本/说明 |
|----|-----------|
| Java | 17（与仓库一致） |
| Spring Boot | 3.4.5 |
| Spring AI | 1.0.1 |
| 端口 | **8086** |
| Memory | `MessageWindowChatMemory` 滑动窗口，最多 20 条 |
| 持久化 | 可切换：`session.memory.store=file`（默认）或 `jdbc` |

## 持久化切换（file / jdbc）

上层 API 不变：`POST /api/chat` + `sessionId`、Controller、Advisor、Tools 均无需改 Java 代码。仅改 `application.yml`（或环境变量 / 启动参数）即可切换 `ChatMemoryRepository` 实现。

```yaml
session:
  memory:
    store: file   # file | jdbc
    file:
      directory: data/session-memory          # 相对仓库根（llm.project-root）或绝对路径
    jdbc:
      url: jdbc:h2:file:./data/session-memory-h2/mem;DB_CLOSE_DELAY=-1;AUTO_SERVER=FALSE
      username: sa
      password: ""
```

| 模式 | 实现 | 数据位置 | 说明 |
|------|------|----------|------|
| `file`（默认） | `FileJsonChatMemoryRepository` | `data/session-memory/{conversationId}.json` | 每会话一个 JSON；原子写；路径穿越防护 |
| `jdbc` | 官方 `JdbcChatMemoryRepository` + H2 文件库 | `data/session-memory-h2/`（H2 库文件） | 仅 `store=jdbc` 时创建 DataSource |

两套 Repository 源码均保留；`@ConditionalOnProperty` 保证运行时只有一个 Bean。

### 切换示例

**file → jdbc**（改 yml 后重启）：

```yaml
session:
  memory:
    store: jdbc
```

**命令行覆盖**（不改 yml 文件）：

```bash
mvn -s .mvn/local-settings.xml -pl modules/06-session-memory spring-boot:run \
  -Dspring-boot.run.arguments="--session.memory.store=jdbc"
```

### 数据目录

| 路径 | 用途 | gitignore |
|------|------|-----------|
| `data/session-memory/` | file 模式 JSON 会话文件 | ✅ |
| `data/session-memory-h2/` | jdbc 模式 H2 文件库 | ✅ |

相对路径在 Maven 启动时会解析到仓库根（`llm.project-root`）；从 IDE 直接运行时若未设置，则相对当前工作目录。

### jdbc 模式学习要点（Spring AI 1.0.1）

- **无 H2 方言/建表脚本**：1.0.1 只提供 `schema-hsqldb.sql`，没有 `schema-h2.sql`。
- **实际做法**：H2 驱动 + 显式 `HsqldbChatMemoryRepositoryDialect` + 手跑官方 `schema-hsqldb.sql`（见 `ChatMemoryStoreConfig.JdbcStoreConfiguration`）。
- **预期 WARN**：`JdbcChatMemoryRepository.builder` 可能提示 dialect 与 URL 不匹配（H2 URL 被探测成 Postgres）——行为正确，可忽略。
- **`spring.ai.chat.memory.repository.jdbc.initialize-schema`**：写在 yml 里但**不生效**——启动类已 exclude `JdbcChatMemoryRepositoryAutoConfiguration`，建表由代码 `initializeH2Schema()` 负责。
- **`conversation_id VARCHAR(36)`**：JDBC 表主键列长度 36；`sessionId` 超过 36 字符会在 jdbc 模式写入失败；file 模式文件名 sanitize 后无此 SQL 限制。

## 运行

```bash
# 单测
mvn -s .mvn/local-settings.xml -pl modules/06-session-memory -am test

# 启动（需 config/llm-settings.json）
mvn -s .mvn/local-settings.xml -pl modules/06-session-memory -am install -DskipTests
mvn -s .mvn/local-settings.xml -pl modules/06-session-memory spring-boot:run
```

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
