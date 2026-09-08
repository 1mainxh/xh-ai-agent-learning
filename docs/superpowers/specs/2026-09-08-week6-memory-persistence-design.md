# Week 6 扩展 — ChatMemory 可切换持久化（File JSON + JDBC）

**日期**：2026-09-08  
**模块**：`modules/06-session-memory`（在现有模块上扩展，不新建周模块）  
**状态**：已口头确认；待用户审阅本规格后进入实现

## 1. 目标

在保留当前 `MessageWindowChatMemory` + `MessageChatMemoryAdvisor` + `sessionId` API 的前提下：

1. 实现 **C**：`FileJsonChatMemoryRepository`（会话消息序列化为 JSON 文件）  
2. 实现 **A**：官方 **JDBC** `ChatMemoryRepository` + **H2 文件库**  
3. **同时保留** 两套代码，通过配置键学习切换  

默认：`session.memory.store=file`。

## 2. 已确认决策

| 决策 | 选择 |
|------|------|
| 切换方式 | `session.memory.store=file\|jdbc`（配置项，非 Profile） |
| JDBC 引擎 | H2 文件库（零外部中间件；日后可换 MySQL/PG） |
| 上层不变 | Controller、`CONVERSATION_ID`、Advisor、Tools、窗口 20 |
| 装配 | `@ConditionalOnProperty`，保证同时只有一个 `ChatMemoryRepository` Bean |

## 3. 架构

```text
ChatController (不变)
    → ChatClient + MessageChatMemoryAdvisor (不变)
        → MessageWindowChatMemory (maxMessages=20)
            → ChatMemoryRepository  ← 仅此处可切换
                 ├─ file  → FileJsonChatMemoryRepository
                 └─ jdbc  → JdbcChatMemoryRepository (H2)
```

### 3.1 配置

```yaml
session:
  memory:
    store: file   # file | jdbc
    file:
      directory: data/session-memory   # 相对仓库根（llm.project-root）或绝对路径
```

JDBC 时（可与主 yml 同文件，或由条件属性激活）：

```yaml
spring:
  datasource:
    url: jdbc:h2:file:./data/session-memory-h2/mem;AUTO_SERVER=FALSE
    driver-class-name: org.h2.Driver
    username: sa
    password:
```

### 3.2 新增/调整类

| 类型 | 职责 |
|------|------|
| `SessionMessageCodec` | `List<Message>` ↔ JSON（含 type 判别：USER / ASSISTANT / SYSTEM 等） |
| `FileJsonChatMemoryRepository` | 实现 `ChatMemoryRepository`；`saveAll` 整表替换写文件；路径安全（防 `../`） |
| `SessionMemoryProperties` | 绑定 `session.memory.*` |
| `ChatMemoryRepositoryConfig` | 条件装配 File / JDBC Repository |
| `SessionMemoryConfig` | 改为注入 `ChatMemoryRepository` 构建 `MessageWindowChatMemory` |

### 3.3 File 仓库行为

- 路径：`{directory}/{sanitizedConversationId}.json`  
- `sanitized`：仅允许安全字符，拒绝路径穿越  
- `saveAll`：原子写（先写临时文件再 move）  
- `findByConversationId`：文件不存在 → 空列表  
- `deleteByConversationId`：删文件  
- `findConversationIds`：扫描目录 `*.json`  

### 3.4 JDBC 仓库行为

- 依赖：`spring-boot-starter-jdbc`、`com.h2database:h2`、Spring AI JDBC chat-memory repository starter（以 **1.0.1** 实际 Maven 坐标为准，实现时查仓库）  
- 使用官方 `JdbcChatMemoryRepository` + H2 dialect / schema 初始化  
- 仅在 `store=jdbc` 时启用 DataSource 相关自动配置（避免 file 模式强依赖库）

### 3.5 `.gitignore`

增加：

```text
data/session-memory/
data/session-memory-h2/
```

## 4. 测试

- `SessionMessageCodecTest`：往返序列化 User/Assistant  
- `FileJsonChatMemoryRepositoryTest`：写 → 新实例读回；跨 conversation 隔离；路径穿越拒绝  
- `JdbcChatMemoryRepositoryIT`（或同模块测）：`store=jdbc` + H2 mem/file，同会话累积、跨会话隔离  
- 现有 `ChatControllerTest` / `ChatMemoryIsolationTest` / `DemoToolsTest` 保持通过（默认 file 或测试属性显式指定）

## 5. 文档

- 更新 `modules/06-session-memory/README.md`：切换说明、目录位置、H2 路径  
- 在 `doc/notes/w06-session-memory.md` 增加「持久化扩展」小节（C/A 对照表 + 配置键）

## 6. 验收清单

- [ ] `store=file` 重启进程后同 sessionId 仍能读到历史（live 或集成测）  
- [ ] `store=jdbc` 同上（H2 文件）  
- [ ] 切换配置无需改 Java 业务代码  
- [ ] 两套 Repository 源码均保留在仓库中  

## 7. 非目标

- Redis / Cassandra  
- 摘要长记忆  
- 改 `/api/chat` 契约  
- Spring AI 2.0 升级  

---

*对应确认：配置键切换 + File JSON 与 JDBC(H2) 并存。*
