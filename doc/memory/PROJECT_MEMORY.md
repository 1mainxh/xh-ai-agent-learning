# 项目记忆（截至 Week 8 → 对接 Week 9）

> 用途：给后续会话 / Agent 快速恢复上下文。  
> 更新节奏：每完成一周模块后回写本节。

## 1. 项目定位

| 项 | 内容 |
|----|------|
| 仓库 | `ai-agent-learing` → GitHub `1mainxh/xh-ai-agent-learning` |
| 目标 | Java 6 年经验转岗 AI Agent / LLM 应用工程 |
| 路线 | 方案 2：约 18 周；每周 5–8h；**Java 主线**（Spring AI 为主，LangChain4j 对照） |
| 当前进度 | Week 1–8 ✅；下一步 **Week 9：RAG 进阶（检索质量）** |
| 分支 | `main` |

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
| W8 | `08-rag-basics` | 切分 + Embedding + SimpleVectorStore + 检索/RAG Chat，`:8088`；笔记 `w08-rag-basics.md` |

## 3. 架构决策（累积）

1. 多模块 Maven；优先依赖上周，暂不抽 `00-core`。  
2. LLM 配置外置 `config/llm-settings.json`；密钥不入库。  
3. JSON 统一 Fastjson2。  
4. 结构化契约 + 本地校验（W2/W3）；框架侧用 `@Tool` 描述（W4/W5）。  
5. modules 公共 API 中文 Javadoc。  
6. 路径：先手写循环（W3）→ Spring AI（W4）→ LangChain4j 对照（W5）→ 会话记忆（W6）→ 可观测（W7）→ RAG 基础（W8）。  
7. W4 选型 **Spring AI 1.0.1 + Boot 3.4**（匹配 Java 17）；Spring AI 2.0/Boot 4 留待评估。  
8. W5 用**纯库 `main` + `exec:java`**（无 Boot Web），突显「库 vs 框架」对比；配置仍复用 `LlmSettingsLoader`。  
9. W6 新建独立模块 `06-session-memory`（端口 8086），不修改 W4；Memory 用进程内 `MessageWindowChatMemory`（窗口 20），`sessionId` 映射 `ChatMemory.CONVERSATION_ID`。  
10. W7 新建独立模块 `07-observability`（端口 8087），**不改 W6**；失败统一 HTTP 200 + `DegradeMessages`；`force-fail` 在 Controller 层降级保证演练可控；Spring AI 1.0.1 超时走 `RestClientCustomizer`。  
11. W8 新建独立模块 `08-rag-basics`（端口 8088），**不改 W6/W7**；`SimpleVectorStore` + `QuestionAnswerAdvisor`；**Chat 与 Embedding 配置拆分**（DeepSeek 无 embeddings；无 Embedding Key 时用 `HashEmbeddingModel`）。

## 4. 可复用积木（Week 9 直接用）

| 积木 | 来自 | Week 9 怎么用 |
|------|------|----------------|
| `SimpleVectorStore` + 落盘 | W8 | 对照 Hybrid / 换向量库前的基线 |
| `/api/rag/search` + score | W8 | 评测命中率、错误召回分析 |
| `QuestionAnswerAdvisor` Chat | W8 | 加 Rerank / 引用标注前后对比 |
| `eval/questions.json` | W8 | 扩到 20–50 条评测集 |
| W7 降级 / 指标模式 | W7 | 检索失败、向量库超时友好降级 |

## 5. Week 9 目标快照（学习计划对齐）

**目标**：从「能搜」到「搜得准」——Hybrid、Rerank、引用、拒答与评测。

**非目标（仍留给更后周）**：生产级向量库运维、完整 Agent 工具拼装（W10）。

## 6. Week 8 已落地要点（归档）

1. `TokenTextSplitter` + 元数据 `source` / `chunkIndex`。  
2. `DocumentIngestService`：扫描 `doc/**/*.md`，`POST /api/rag/ingest`。  
3. `SimpleVectorStore` → `data/rag-vector-store.json`；启动可 load。  
4. `POST /api/rag/search`：TopK + score。  
5. `POST /api/chat`：`QuestionAnswerAdvisor` + citations。  
6. Embedding：`rag.embedding.*` 或 `HashEmbeddingModel`。

## 7. 常用路径

```text
modules/08-rag-basics/               # W8 RAG 主线
modules/07-observability/            # W7 可观测
modules/06-session-memory/           # W6 会话记忆
doc/notes/w08-rag-basics.md
doc/notes/w07-observability-drill.md
doc/memory/PROJECT_MEMORY.md
config/llm-settings.json             # 勿提交
.cursor/rules/chinese-comments.mdc
.cursor/rules/project-memory.mdc
```

## 8. 下次会话开场提示（可复制）

```text
继续 ai-agent-learing：已完成 Week1–Week8。
请按学习计划与 doc/memory/PROJECT_MEMORY.md 搭建 Week9：
RAG 进阶（Hybrid / Rerank / 评测集）。
遵守中文注释，复用 08-rag-basics 检索基线；先给简要设计再实现。
```

---

*最后更新：2026-09-10（Week 8 完成，对接 Week 9 检索质量）*
