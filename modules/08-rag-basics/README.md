# 08-rag-basics（Week 8）

Spring Boot + Spring AI：**文档切分 → Embedding → SimpleVectorStore → TopK 检索 → QuestionAnswerAdvisor RAG Chat**。

对照学习计划 Week 8：吃透「文档如何变成可检索知识」。本周不改 W6/W7；不做 Hybrid / Rerank。

## 能力

| API | 说明 |
|-----|------|
| `POST /api/rag/ingest?rebuild=true` | 扫描 `doc/**/*.md` 切分入库并落盘 |
| `POST /api/rag/search` | `{query, topK?}` → hits（content / score / metadata） |
| `POST /api/chat` | `{message}` → `{answer, citations}`（QuestionAnswerAdvisor） |

## 技术选型

| 项 | 说明 |
|----|------|
| Java / Boot / Spring AI | 17 / 3.4.5 / 1.0.1 |
| 端口 | **8088** |
| 向量库 | `SimpleVectorStore` → `data/rag-vector-store.json` |
| 切分 | `TokenTextSplitter`（`rag.chunk-size`） |
| Chat | `config/llm-settings.json`（可继续用 DeepSeek） |
| Embedding | **独立** `rag.embedding.*` / 环境变量；无 key 时用 `HashEmbeddingModel`（仅教学） |

> DeepSeek 无官方 `/embeddings`。真检索请配置 OpenAI 兼容 Embedding（如 OpenAI、硅基流动等）。

## 配置

```yaml
rag:
  docs-path: doc
  vector-store-file: data/rag-vector-store.json
  ingest-on-startup: false
  top-k: 4
  chunk-size: 800
  embedding:
    base-url: ${RAG_EMBEDDING_BASE_URL:}
    api-key: ${RAG_EMBEDDING_API_KEY:}
    model: ${RAG_EMBEDDING_MODEL:text-embedding-3-small}
```

## 运行

```bash
# 单测（不调外网）
mvn -s .mvn/local-settings.xml -pl modules/08-rag-basics -am test

# 启动（需 config/llm-settings.json；Embedding 可选）
export RAG_EMBEDDING_BASE_URL=https://api.openai.com
export RAG_EMBEDDING_API_KEY=sk-...
mvn -s .mvn/local-settings.xml -pl modules/08-rag-basics spring-boot:run
```

```bash
# 入库
curl -s -X POST 'http://localhost:8088/api/rag/ingest?rebuild=true' | jq

# 检索
curl -s -X POST http://localhost:8088/api/rag/search \
  -H 'Content-Type: application/json' \
  -d '{"query":"Week 8 端口","topK":4}' | jq

# RAG 问答
curl -s -X POST http://localhost:8088/api/chat \
  -H 'Content-Type: application/json' \
  -d '{"message":"本模块监听哪个端口？"}' | jq
```

评测问题集：`classpath:eval/questions.json`；笔记见 `doc/notes/w08-rag-basics.md`。
