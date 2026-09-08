# Week 6 — 会话记忆与多轮状态设计

**日期**：2026-09-08  
**模块**：`modules/06-session-memory`  
**状态**：已口头确认方案 A + Memory 方案 1；待用户审阅本规格后进入实现计划

## 1. 背景与目标

对照学习计划 Week 6「会话记忆与多轮状态」：

- **目标**：解决「多轮对话上下文怎么管」。
- **实操**：新模块实现会话级 Memory（内存版优先），API 带 `sessionId`。
- **产出**：可多轮追问的 `POST /api/chat`；笔记 `doc/notes/w06-session-memory.md`。
- **验收**：同一会话能引用前 3 轮信息；换 session 不串话；能说清短记忆 vs 长记忆、摘要压缩的基本取舍。

## 2. 已确认决策

| 决策 | 选择 | 理由 |
|------|------|------|
| 模块落点 | **新模块 `06-session-memory`** | 每周一模块；保留 W4 为无状态 Tool 对照 |
| Memory 实现 | **`MessageWindowChatMemory` + `MessageChatMemoryAdvisor`** | Spring AI 1.0 推荐路径 |
| 存储 | **默认内存仓库**（进程内） | 本周验收足够；Redis/JDBC 仅笔记点名 |
| 工具 | 对齐 W4：`getCurrentDateTime`、`readDoc` | 变量少，专注 Memory |
| 配置 | 复用 `config/llm-settings.json` + 环境监听器桥接 | 与 W4 一致 |
| 非目标 | 无 Redis/DB、无 RAG、不改 W4、不重做 LangChain4j、不升 Spring AI 2.0 | 计划与项目记忆边界 |

## 3. 架构

```text
POST /api/chat { sessionId, message }
        │
        ▼
ChatController ──校验 sessionId / message──► 400 if blank
        │
        ▼
ChatClient.prompt()
  .user(message)
  .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, sessionId))
  .call()
        │
        ├── MessageChatMemoryAdvisor ──读写──► MessageWindowChatMemory
        └── @Tool DemoTools（时间 / 读 doc）
        │
        ▼
{ sessionId, answer }
```

### 3.1 组件清单

| 类型 | 职责 |
|------|------|
| `SessionMemoryApplication` | Boot 入口；注册配置监听器 |
| `LlmSettingsEnvironmentListener` | 注入 `spring.ai.openai.*` 与 `llm.project-root`（对齐 W4） |
| `SessionMemoryConfig` | `ChatMemory`、`MessageChatMemoryAdvisor`、`DemoTools`、`ChatClient` |
| `DemoTools` | 与 W4 同能力（可复制实现，暂不抽 `00-core`） |
| `ChatRequest` | `sessionId` + `message` |
| `ChatResponse` | `sessionId` + `answer` |
| `ChatController` | 校验并透传 `CONVERSATION_ID` |

### 3.2 依赖与运行

- 父 POM 注册模块；Boot **3.4.5** + Spring AI **1.0.1**（与 W4 相同 BOM）
- 依赖：`01-hello-llm`、`spring-boot-starter-web`、`spring-ai-starter-model-openai`、test
- 端口：**8086**
- 构建：`mvn -s .mvn/local-settings.xml -pl modules/06-session-memory -am test|spring-boot:run`

### 3.3 API 契约

**请求**

```json
{ "sessionId": "s1", "message": "我叫小明" }
```

**响应**

```json
{ "sessionId": "s1", "answer": "你好，小明" }
```

- `sessionId`、`message` 任一空白 → HTTP 400，`answer` 为错误说明字符串（或同等清晰错误体）。
- 每次调用必须传入 `ChatMemory.CONVERSATION_ID`；不得依赖默认 conversation id。

### 3.4 Memory 参数

- 使用 `MessageWindowChatMemory`（窗口大小建议 **20** 条消息，实现时可配置常量）。
- 窗口满时丢弃最旧消息（框架默认行为）；本周**不**做摘要压缩实现，仅在笔记说明取舍。

## 4. 数据流与错误处理

1. 启动时加载 `config/llm-settings.json`；缺失则快速失败。
2. 合法请求：Advisor 按 `sessionId` 取历史 → 拼 prompt → 可能 tool call → 写回 memory → 返回最终文本。
3. 非法请求：不调用模型，直接 400。
4. 工具失败：以工具返回字符串回灌模型（与 W4 一致），不向用户甩堆栈。

## 5. 测试

- `ChatControllerTest`：空白 `sessionId` / `message` → 400；合法请求透传并返回 answer（mock `ChatClient`）。
- Memory 隔离测试（优先不依赖真实 LLM）：向同一 conversationId 追加多轮消息后可读到历史；不同 id 互不污染（可测 `ChatMemory` / repository 行为，或带 stub 的集成测）。
- 可选 live curl：同 session 追问「我叫什么」；换 session 应不知道。

## 6. 文档产出

| 文件 | 内容 |
|------|------|
| `modules/06-session-memory/README.md` | 端口、请求示例、同/跨 session 验收步骤 |
| `doc/notes/w06-session-memory.md` | 短/长记忆、摘要压缩、隔离、为何先内存；对照 LangChain4j Memory 一行即可 |
| `doc/memory/PROJECT_MEMORY.md` + `.cursor/rules/project-memory.mdc` | 完成后回写 Week6 ✅，对接 Week7 |

## 7. 验收清单

- [ ] 模块可启动，`POST :8086/api/chat` 可用
- [ ] 同一 `sessionId` 连续 ≥3 轮能引用前文信息（live 或等价集成）
- [ ] 不同 `sessionId` 不串话
- [ ] 单测覆盖校验与隔离核心路径
- [ ] 对比/概念笔记存在，能口头讲清短记忆 vs 长记忆取舍

## 8. 范围外（明确不做）

- Redis / JDBC / 向量记忆 Advisor
- RAG、敏感信息过滤产品化（笔记可点名）
- 修改 `04-spring-ai-tools` 行为
- LangChain4j 再写一版 Memory 模块
- Spring AI 2.0 / Boot 4 升级

---

*本规格对应用户确认：新模块 A + MessageWindowChatMemory 内存版。*
