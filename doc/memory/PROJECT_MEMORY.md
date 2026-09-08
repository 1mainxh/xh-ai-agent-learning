# 项目记忆（截至 Week 7 → 对接 Week 8）

> 用途：给后续会话 / Agent 快速恢复上下文。  
> 更新节奏：每完成一周模块后回写本节。

## 1. 项目定位

| 项 | 内容 |
|----|------|
| 仓库 | `ai-agent-learing` → GitHub `1mainxh/xh-ai-agent-learning` |
| 目标 | Java 6 年经验转岗 AI Agent / LLM 应用工程 |
| 路线 | 方案 2：约 18 周；每周 5–8h；**Java 主线**（Spring AI 为主，LangChain4j 对照） |
| 当前进度 | Week 1–7 ✅；下一步 **Week 8：RAG 基础（切分与向量化）** |
| 分支 | `cursor/week1-hello-llm-and-config` |

## 2. 已完成模块

| 周 | 模块 | 一句话 |
|----|------|--------|
| W1 | `01-hello-llm` | OpenAI 兼容 sync/stream + `config/llm-settings.json` + Fastjson2 |
| W2 | `02-structured-output` | 结构化 JSON 契约 + 校验重试 + 温度评测 |
| W3 | `03-mini-agent-loop` | 手写伪 Agent：`tool_call`/`final` + 本地工具 |
| W4 | `04-spring-ai-tools` | Spring Boot 3.4.5 + Spring AI 1.0.1：`ChatClient` + `@Tool`，`POST /api/chat:8084` |
| W5 | `05-langchain4j-tools` | LangChain4j 1.19.0：`AiServices` + `@Tool`，`exec:java`；笔记 `w05-spring-ai-vs-langchain4j.md` |
| W6 | `06-session-memory` | `MessageWindowChatMemory` + Advisor，`POST /api/chat:8086` + `sessionId`；笔记 `w06-session-memory.md` |
| W7 | `07-observability` | traceId + 日志脱敏 + 指标 + 工具失败降级 + 超时 + 教学熔断，`POST /api/chat:8087`；笔记 `w07-observability-drill.md` |

## 3. 架构决策（累积）

1. 多模块 Maven；优先依赖上周，暂不抽 `00-core`。  
2. LLM 配置外置 `config/llm-settings.json`；密钥不入库。  
3. JSON 统一 Fastjson2。  
4. 结构化契约 + 本地校验（W2/W3）；框架侧用 `@Tool` 描述（W4/W5）。  
5. modules 公共 API 中文 Javadoc。  
6. 路径：先手写循环（W3）→ Spring AI（W4）→ LangChain4j 对照（W5）→ 会话记忆（W6）→ 可观测（W7）。  
7. W4 选型 **Spring AI 1.0.1 + Boot 3.4**（匹配 Java 17）；Spring AI 2.0/Boot 4 留待评估。  
8. W5 用**纯库 `main` + `exec:java`**（无 Boot Web），突显「库 vs 框架」对比；配置仍复用 `LlmSettingsLoader`。  
9. W6 新建独立模块 `06-session-memory`（端口 8086），不修改 W4；Memory 用进程内 `MessageWindowChatMemory`（窗口 20），`sessionId` 映射 `ChatMemory.CONVERSATION_ID`。  
10. W7 新建独立模块 `07-observability`（端口 8087），**不改 W6**；失败统一 HTTP 200 + `DegradeMessages`；`force-fail` 在 Controller 层降级保证演练可控；Spring AI 1.0.1 超时走 `RestClientCustomizer`。

## 4. 可复用积木（Week 8 直接用）

| 积木 | 来自 | Week 8 怎么用 |
|------|------|----------------|
| `ChatClient` + Advisor 链 | W6/W7 | 在 RAG Advisor 或检索后注入上下文 |
| `POST /api/chat` + `sessionId` + `traceId` | W7 | 检索片段引用与日志关联 |
| `DemoTools` | W4/W6/W7 | 与 RAG 并存，验证工具 + 检索混合场景 |
| 降级 / 指标模式 | W7 | 检索失败、向量库超时时的友好降级 |
| W7 演练清单 | W7 | 线上故障排查模板可复用于 RAG 召回问题 |

## 5. Week 8 目标快照（学习计划对齐）

**目标**：RAG 基础——文档切分、向量化、入库与最小检索链路。

**实操**：

- 文本切分策略（固定窗口 / 段落 / 标题感知）
- Embedding + 向量存储（进程内或轻量库起步）
- 检索结果注入 ChatClient / Advisor
- 简单评测问题集（先 5–10 条）

**非目标**：Hybrid 检索、Rerank、生产级向量库运维、Spring AI 2.0 升级。

## 6. Week 7 已落地要点（归档）

1. `TraceIdFilter`：`X-Trace-Id` → MDC + 响应头 + 请求属性。  
2. 日志：`LogPreview` 截断 message/answer（默认 32 字符）。  
3. 失败：工具 / 模型 / 熔断 → `DegradeMessages`；异常细节仅服务端日志。  
4. 指标：`ChatMetrics` + `GET /api/metrics`（calls/failures/toolHits/lastLatencyMs/breakerOpen）。  
5. 教学熔断：`SimpleCircuitBreaker` 滑动窗口失败率。  
6. 单测：`ChatControllerTest`、`ChatControllerForceFailTest` 等。

## 7. 常用路径

```text
modules/07-observability/            # W7 主线
modules/06-session-memory/           # W6 会话记忆
modules/05-langchain4j-tools/        # W5 对照
modules/04-spring-ai-tools/          # W4 无状态 Tool 基准
doc/notes/w07-observability-drill.md
doc/notes/w06-session-memory.md
doc/notes/w05-spring-ai-vs-langchain4j.md
doc/memory/PROJECT_MEMORY.md
config/llm-settings.json             # 勿提交
.cursor/rules/chinese-comments.mdc
.cursor/rules/project-memory.mdc
```

## 8. 下次会话开场提示（可复制）

```text
继续 ai-agent-learing：已完成 Week1–Week7。
请按学习计划与 doc/memory/PROJECT_MEMORY.md 搭建 Week8：
RAG 基础（切分、Embedding、向量检索注入 ChatClient）。
遵守中文注释，复用 config/llm-settings.json 与 W7 ChatClient + Memory 结构。
先给简要设计再实现。
```

---

*最后更新：2026-09-08（Week 7 完成，对接 Week 8 RAG）*
