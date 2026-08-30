# 项目记忆（截至 Week 5 → 对接 Week 6）

> 用途：给后续会话 / Agent 快速恢复上下文。  
> 更新节奏：每完成一周模块后回写本节。

## 1. 项目定位

| 项 | 内容 |
|----|------|
| 仓库 | `ai-agent-learing` → GitHub `1mainxh/xh-ai-agent-learning` |
| 目标 | Java 6 年经验转岗 AI Agent / LLM 应用工程 |
| 路线 | 方案 2：约 18 周；每周 5–8h；**Java 主线**（Spring AI 为主，LangChain4j 对照） |
| 当前进度 | Week 1–5 ✅；下一步 **Week 6：会话记忆与多轮状态** |
| 分支 | `cursor/week1-hello-llm-and-config` |

## 2. 已完成模块

| 周 | 模块 | 一句话 |
|----|------|--------|
| W1 | `01-hello-llm` | OpenAI 兼容 sync/stream + `config/llm-settings.json` + Fastjson2 |
| W2 | `02-structured-output` | 结构化 JSON 契约 + 校验重试 + 温度评测 |
| W3 | `03-mini-agent-loop` | 手写伪 Agent：`tool_call`/`final` + 本地工具 |
| W4 | `04-spring-ai-tools` | Spring Boot 3.4.5 + Spring AI 1.0.1：`ChatClient` + `@Tool`，`POST /api/chat:8084` |
| W5 | `05-langchain4j-tools` | LangChain4j 1.19.0：`AiServices` + `@Tool`，`exec:java`；笔记 `w05-spring-ai-vs-langchain4j.md` |

## 3. 架构决策（累积）

1. 多模块 Maven；优先依赖上周，暂不抽 `00-core`。  
2. LLM 配置外置 `config/llm-settings.json`；密钥不入库。  
3. JSON 统一 Fastjson2。  
4. 结构化契约 + 本地校验（W2/W3）；框架侧用 `@Tool` 描述（W4/W5）。  
5. modules 公共 API 中文 Javadoc。  
6. 路径：先手写循环（W3）→ Spring AI（W4）→ LangChain4j 对照（W5）。  
7. W4 选型 **Spring AI 1.0.1 + Boot 3.4**（匹配 Java 17）；Spring AI 2.0/Boot 4 留待评估。  
8. W5 用**纯库 `main` + `exec:java`**（无 Boot Web），突显「库 vs 框架」对比；配置仍复用 `LlmSettingsLoader`。

## 4. 可复用积木（Week 6 直接用）

| 积木 | 来自 | Week 6 怎么用 |
|------|------|----------------|
| `ChatClient` + `defaultTools` | W4 | 在 Boot 服务上挂 ChatMemory Advisor，带 sessionId |
| `DemoTools`（时间 + 读 doc） | W4/W5 | 工具能力不变，验证多轮追问仍能触发 |
| `POST /api/chat` | W4 | 扩展请求体加 `sessionId`，实现会话隔离 |
| W5 对比笔记 Memory 行 | W5 | Spring AI `ChatMemory` vs LangChain4j `MessageWindowChatMemory` 选型参考 |
| W3 手写循环心智 | W3 | 理解框架替我们维护的消息列表与 tool 往返 |

## 5. Week 6 目标快照（学习计划对齐）

**目标**：解决「多轮对话上下文怎么管」。

**实操**：

- 在 W4 Boot 模块（或新模块）实现会话级 Memory
- 内存版优先 → 可选 Redis/DB 持久化
- API 带 `sessionId`：同一会话能引用前几轮；换 session 不串话

**验收**：

- 同一会话能引用前 3 轮信息
- 换 session 不串话
- 能说清短记忆 vs 长记忆、摘要压缩的基本取舍

**非目标**：本周不做 RAG 深挖、不重做 LangChain4j 对照、不升级 Spring AI 2.0。

## 6. Week 6 建议设计要点

1. 入口：延续 W4 `04-spring-ai-tools` 的 `POST /api/chat`，请求/响应加 `sessionId`。  
2. 记忆：Spring AI `ChatMemory` / MessageChatMemoryAdvisor；LangChain4j 侧仅作概念对照，不必再写完整模块。  
3. 存储：先 `ConcurrentHashMap<sessionId, ChatMemory>` 内存版；Redis/DB 作为可选加分项。  
4. 系统提示与工具注册保持 W4 一致，避免变量干扰 Memory 验收。  
5. 单测：至少覆盖「同 session 多轮引用」与「跨 session 隔离」两条路径。

## 7. 常用路径

```text
modules/04-spring-ai-tools/          # W4 主线（Week6 扩展基准）
modules/05-langchain4j-tools/        # W5 对照
doc/notes/w04-spring-ai-tools.md
doc/notes/w05-spring-ai-vs-langchain4j.md
doc/memory/PROJECT_MEMORY.md
config/llm-settings.json             # 勿提交
.cursor/rules/chinese-comments.mdc
.cursor/rules/project-memory.mdc
```

## 8. 下次会话开场提示（可复制）

```text
继续 ai-agent-learing：已完成 Week1–Week5。
请按学习计划与 doc/memory/PROJECT_MEMORY.md 搭建 Week6：
在 Spring AI 模块实现会话级 Memory（带 sessionId），
内存版优先，同 session 多轮可引用、跨 session 不串话。
遵守中文注释，复用 config/llm-settings.json 与 W4 ChatClient 结构。
先给简要设计再实现。
```

---

*最后更新：2026-08-30（Week 5 完成，对接 Week 6）*
