# 09-rag-quality（Week 9）

Spring Boot + Spring AI：**Hybrid（向量 + 关键词 RRF）+ 教学本地 Rerank + 引用/拒答 + 评测对照**。

对照 W8 朴素向量 RAG——本周不改 `08-rag-basics` 源码。

## 能力

| API | 说明 |
|-----|------|
| `POST /api/rag/ingest?rebuild=true` | 切分入库 + 重建 KeywordIndex |
| `POST /api/rag/search` | `{query, topK?, mode}` → hits（多路分数） |
| `POST /api/chat` | `{message, mode?}` → answer / refused / citations |
| `POST /api/rag/eval` | naive vs hybrid_rerank 命中率等 |

`mode`：`naive` | `hybrid` | `hybrid_rerank`（默认）

## 技术选型

| 项 | 说明 |
|----|------|
| 端口 | **8089** |
| Hybrid | 向量 TopN + 倒排 TopN → RRF |
| Rerank | `α·vector + β·keywordOverlap`（本地） |
| 拒答 | 无命中或 topScore &lt; `rag.refuse-score-threshold` 时不调 Chat |
| 向量落盘 | `data/rag-quality-vector-store.json` |

## 运行

```bash
mvn -s .mvn/local-settings.xml -pl modules/09-rag-quality -am test

mvn -s .mvn/local-settings.xml -pl modules/09-rag-quality spring-boot:run
```

```bash
curl -s -X POST 'http://localhost:8089/api/rag/ingest?rebuild=true' | jq

curl -s -X POST http://localhost:8089/api/rag/search \
  -H 'Content-Type: application/json' \
  -d '{"query":"SimpleVectorStore","mode":"naive","topK":4}' | jq

curl -s -X POST http://localhost:8089/api/rag/search \
  -H 'Content-Type: application/json' \
  -d '{"query":"SimpleVectorStore","mode":"hybrid_rerank","topK":4}' | jq

curl -s -X POST http://localhost:8089/api/rag/eval | jq
```

笔记：`doc/notes/w09-rag-quality.md`；评测题：`classpath:eval/questions.json`（24 条）。
