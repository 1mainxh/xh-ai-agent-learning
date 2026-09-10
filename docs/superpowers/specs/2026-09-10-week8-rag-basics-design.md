# Week 8 — RAG 基础（切分与向量化）设计

**日期**：2026-09-10  
**模块**：`modules/08-rag-basics`  
**状态**：已确认向量库方案 A（SimpleVectorStore）；进入实现

## 1. 背景与目标

对照学习计划 Week 8「RAG 基础：切分与向量化」：

- **目标**：吃透「文档如何变成可检索知识」。
- **实操**：导入本项目 `doc/` Markdown；切分 → Embedding → 本地向量索引；检索 API + 最小 RAG Chat。
- **产出**：可运行模块 + 入库/检索 API + `doc/notes/w08-rag-basics.md`（含 5–10 条评测问）。
- **验收**：给定问题返回 TopK 片段并带相似度；ChatClient 能基于检索上下文作答。

## 2. 已确认决策

| 决策 | 选择 | 理由 |
|------|------|------|
| 模块落点 | **新模块 `08-rag-basics`** | 每周一模块；不改 W6/W7 |
| 向量库 | **SimpleVectorStore** + JSON 落盘 | 零 Docker，跑通链路 |
| Embedding | **独立 OpenAI 兼容端点**（`rag.embedding.*`） | DeepSeek 无官方 `/embeddings`；Chat 仍用 `llm-settings.json` |
| 切分 | `TokenTextSplitter`（可配 chunkSize） | 覆盖「固定窗口」；段落/标题感知留给笔记说明 |
| RAG 注入 | `QuestionAnswerAdvisor` | Spring AI 最小 RAG 路径 |
| 非目标 | Hybrid、Rerank、PGVector、摘要长记忆、Tool 混排、完整观测、Spring AI 2.0 | 计划边界 |

## 3. 架构

```text
doc/**/*.md
    │
    ▼
DocumentIngestService ── TokenTextSplitter ── EmbeddingModel
    │                                              │
    └──────────────► SimpleVectorStore ◄───────────┘
                           │
              ┌────────────┼────────────┐
              ▼            ▼            ▼
     POST /api/rag/ingest  search     ChatClient
                           │       + QuestionAnswerAdvisor
                           ▼
                  POST /api/rag/search
                  （TopK + score + metadata）
```

### 3.1 组件清单

| 类型 | 职责 |
|------|------|
| `RagApplication` | Boot 入口；注册配置 Listener |
| `LlmSettingsEnvironmentListener` | Chat：注入 `spring.ai.openai.*`；记录 `llm.project-root` |
| `RagProperties` | `rag.*` 绑定（路径、topK、chunk、embedding） |
| `RagConfig` | EmbeddingModel、SimpleVectorStore、Splitter、ChatClient、Advisor |
| `DocumentIngestService` | 扫描 Markdown、切分、写入、落盘；启动 load / 可选 ingest-on-startup |
| `RagIngestController` | `POST /api/rag/ingest` |
| `RagSearchController` | `POST /api/rag/search` |
| `ChatController` | `POST /api/chat` |
| DTO | Ingest/Search/Chat 请求响应 |

### 3.2 依赖与运行

- Boot **3.4.5** + Spring AI **1.0.1**；依赖 `01-hello-llm`
- 额外：`spring-ai-advisors-vector-store`（SimpleVectorStore 随 vector-store / openai 传递依赖引入时显式声明 `spring-ai-vector-store` 若需要）
- 端口：**8088**
- 构建：`mvn -s .mvn/local-settings.xml -pl modules/08-rag-basics -am test|spring-boot:run`

### 3.3 API 契约

**入库** `POST /api/rag/ingest`

```json
{ "chunkCount": 42, "sourceFiles": 9 }
```

**检索** `POST /api/rag/search`

```json
{ "query": "什么是 RAG？", "topK": 4 }
```

```json
{
  "query": "什么是 RAG？",
  "hits": [
    { "content": "...", "score": 0.82, "metadata": { "source": "notes/w08-….md", "chunkIndex": 0 } }
  ]
}
```

**问答** `POST /api/chat`

```json
{ "message": "本项目 Week 7 端口是多少？" }
```

```json
{ "answer": "…", "citations": [ { "source": "…", "score": 0.7 } ] }
```

（citations 以检索结果为准；若 Advisor 不暴露片段，可由 Controller 先 search 再拼装或仅返回 answer。）

## 4. Embedding 配置

```yaml
rag:
  embedding:
    base-url: ${RAG_EMBEDDING_BASE_URL:}
    api-key: ${RAG_EMBEDDING_API_KEY:}
    model: ${RAG_EMBEDDING_MODEL:text-embedding-3-small}
```

- `api-key` 为空：使用确定性 **HashEmbeddingModel**（教学/单测，不调外网）。
- 有 key：`OpenAiApi` + `OpenAiEmbeddingModel`（与 DeepSeek Chat base-url **隔离**）。

## 5. 测试策略

- HashEmbeddingModel：同文相同向量；可验证 TopK / 入库条数。
- Controller：MockMvc；Chat 可 Mock `ChatClient`。
- 不强制集成真实 Embedding/Chat API。

## 6. 文档与记忆

- `modules/08-rag-basics/README.md`
- `doc/notes/w08-rag-basics.md`（概念 + 评测问）
- `PROJECT_MEMORY.md` / `project-memory.mdc` → Week1–8 ✅，下一步 Week9

## 7. 非目标（再次强调）

- Hybrid / Rerank / 生产向量库运维
- 改 W6/W7 源码；升 Spring AI 2.0
