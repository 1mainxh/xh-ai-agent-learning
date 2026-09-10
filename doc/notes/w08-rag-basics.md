# Week 8 笔记：RAG 基础（切分与向量化）

> 模块：`modules/08-rag-basics`（端口 **8088**）

## 1. 一条链路在做什么

```text
Markdown 文档
  → TokenTextSplitter（固定近似 token 窗口）
  → EmbeddingModel（文本 → 向量）
  → SimpleVectorStore（余弦相似度 TopK）
  → QuestionAnswerAdvisor（把片段塞进 Prompt）
  → ChatClient 生成回答
```

**验收**：`POST /api/rag/search` 能返回带 `score` 的片段；`POST /api/chat` 能基于 `doc/` 作答。

## 2. 切分策略（本周实现 vs 概念）

| 策略 | 本周 | 说明 |
|------|------|------|
| 固定窗口 | ✅ `TokenTextSplitter` + `rag.chunk-size` | 实现简单，边界可能切断语义 |
| 窗口重叠 | 配置项保留，Splitter 无 overlap API | 笔记对照用；Week9 可换实现 |
| 段落 / 标题感知 | ❌ 未做 | 可按 Markdown `#` / 空行预切再 embedding |

元数据：`source`（相对 `doc/`）、`chunkIndex`；Document id = `source#chunkIndex`。

## 3. Embedding 与 DeepSeek

当前学习主线 Chat 可用 DeepSeek，但 **DeepSeek 官方不提供 embeddings**。  
因此 Chat 与 Embedding **拆配置**：

- Chat：`config/llm-settings.json` → `spring.ai.openai.*`
- Embedding：`RAG_EMBEDDING_BASE_URL` / `RAG_EMBEDDING_API_KEY` / `RAG_EMBEDDING_MODEL`
- 无 Embedding Key：自动 `HashEmbeddingModel`（确定性假向量，只适合跑通链路）

## 4. SimpleVectorStore

- 进程内 `ConcurrentHashMap` + JSON 落盘 `data/rag-vector-store.json`
- `ingest?rebuild=true`：新建临时库 → save → `load` 覆盖 Bean
- 零 Docker；生产可换成 PGVector / Milvus（Week 后续）

## 5. QuestionAnswerAdvisor

检索后把片段拼进 user prompt（上下文分隔线之间），并要求「不在上下文则说无法回答」。  
Controller 从 `qa_retrieved_documents` 抽出 `citations`（source + score）。

## 6. 评测问题集（8 条）

手工跑 search / chat，记录 Top1 `source` 是否合理：

1. Week 8 模块端口是多少？ → 期望提到 8088 / w08 笔记  
2. SimpleVectorStore 存在哪里？ → `data/rag-vector-store.json`  
3. 为什么 Embedding 不能只用 DeepSeek？ → 无官方 embeddings  
4. 入库接口路径是什么？ → `/api/rag/ingest`  
5. QuestionAnswerAdvisor 做什么？ → 检索注入 Prompt  
6. TokenTextSplitter 的作用？ → 固定窗口切分  
7. 本周非目标有哪些？ → Hybrid / Rerank / PGVector…  
8. 如何配置独立 Embedding？ → `RAG_EMBEDDING_*`

机器可读副本：`modules/08-rag-basics/src/main/resources/eval/questions.json`。

## 7. 故障排查速查

| 现象 | 可能原因 |
|------|----------|
| search 全空 | 未 ingest；或 Hash/真模型混用导致旧索引维度不一致 → rebuild |
| chat 胡说 | 阈值/TopK 不当；或未 ingest；或上下文被切碎 |
| Embedding 4xx | 仍指向 DeepSeek base-url → 检查 `rag.embedding.base-url` |
| search 全空（Hash 模式） | `SimpleVectorStore` 过滤 `score >= threshold`（默认 0）；负余弦会被丢掉。本模块 `HashEmbeddingModel` 使用非负分量避免此坑 |
| 入库很慢 | 真 Embedding 按 chunk 计费/限流，先缩小 `doc/` 或 chunk |

## 8. 与下周边界

- **Week 9**：Hybrid、Rerank、更大评测集、错误召回分析  
- **本周不做**：上述进阶能力、改 W6 源码、升 Spring AI 2.0
