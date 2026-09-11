# 项目记忆（截至 Week 9 → 对接 Week 10）

> 用途：给后续会话 / Agent 快速恢复上下文。  
> 更新节奏：每完成一周模块后回写本节。

## 1. 项目定位

| 项 | 内容 |
|----|------|
| 仓库 | `ai-agent-learing` → GitHub `1mainxh/xh-ai-agent-learning` |
| 目标 | Java 6 年经验转岗 AI Agent / LLM 应用工程 |
| 路线 | 方案 2：约 18 周；每周 5–8h；**Java 主线**（Spring AI 为主，LangChain4j 对照） |
| 当前进度 | Week 1–9 ✅；下一步 **Week 10：Tool 生态** |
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
| W9 | `09-rag-quality` | Hybrid RRF + 本地 Rerank + 拒答 + 评测对照，`:8089`；笔记 `w09-rag-quality.md` |

## 3. 架构决策（累积）

1. 多模块 Maven；优先依赖上周，暂不抽 `00-core`。  
2. LLM 配置外置 `config/llm-settings.json`；密钥不入库。  
3. JSON 统一 Fastjson2（W9 评测读写可用 Jackson Boot 默认）。  
4. modules 公共 API 中文 Javadoc。  
5. W8：`SimpleVectorStore` + Chat/Embedding 配置拆分。  
6. W9：独立模块不改 W8；检索自管（naive/hybrid/hybrid_rerank）；教学本地 Rerank；拒答阈值短路。

## 4. 可复用积木（Week 10 直接用）

| 积木 | 来自 | Week 10 怎么用 |
|------|------|----------------|
| Hybrid / Rerank 检索 | W9 | 作为「知识库检索」工具后端 |
| `/api/rag/search` + mode | W9 | Agent 工具封装检索 |
| 拒答策略 | W9 | 工具无结果时的失败语义 |
| W4/W6 `@Tool` | W4/W6 | 工具粒度与 schema 对照 |

## 5. Week 10 目标快照

**目标**：工具设计像 API——粒度、schema、幂等、权限、副作用。  
**实操**：接 3–5 个真实工具（知识库检索、HTTP、SQL 只读等）。

## 6. Week 9 已落地要点

1. `KeywordIndex` + `SimpleTokenizer`。  
2. `HybridRetrievalService`：RRF 融合。  
3. `LocalReranker`：α/β 加权。  
4. Chat 拒答不调 LLM；citations 强制返回。  
5. `POST /api/rag/eval`：naive vs hybrid_rerank。  
6. 评测题 24 条；笔记含错误召回分析模板。

## 7. 常用路径

```text
modules/09-rag-quality/
modules/08-rag-basics/
doc/notes/w09-rag-quality.md
doc/memory/PROJECT_MEMORY.md
```

## 8. 下次会话开场提示

```text
继续 ai-agent-learing：已完成 Week1–Week9。
请按学习计划搭建 Week10：Tool 生态（3–5 个真实工具）。
复用 09 检索作为知识库工具；先给简要设计再实现。
```

---

*最后更新：2026-09-11（Week 9 完成，对接 Week 10 Tool）*
