# Week 9 — RAG 进阶（检索质量）设计

**日期**：2026-09-11  
**模块**：`modules/09-rag-quality`  
**状态**：已确认（本地 Rerank + 完整对照模块）

## 1. 背景与目标

对照学习计划 Week 9「从能搜到搜得准」：

- **学习**：Hybrid（关键词 + 向量）、Rerank、引用标注、拒答
- **实操**：≥20 条评测题，对比「朴素 RAG vs Hybrid+Rerank」
- **产出**：评测指标（命中率 / 含引用率 / 拒答率）+ 错误召回分析笔记
- **验收**：能解释一次错误召回的原因与改进动作

## 2. 已确认决策

| 决策 | 选择 |
|------|------|
| 模块 | 新模块 `09-rag-quality`，端口 **8089** |
| Rerank | 教学本地（α·向量分 + β·词重叠） |
| Hybrid | 向量 TopN + 关键词倒排 TopN → **RRF** |
| Chat | 先检索再注入 Prompt（非 QuestionAnswerAdvisor），便于切 mode |
| 边界 | 不改 W8；无远程 Rerank；无生产向量库；不升 Spring AI 2.0 |

## 3. 架构

```text
doc/**/*.md
    → TokenTextSplitter
    → SimpleVectorStore + KeywordIndex
query + mode
    naive          → vector TopK
    hybrid         → vector∪keyword → RRF
    hybrid_rerank  → RRF → LocalReranker → TopK
    → Chat（citations + 拒答阈值）
    → EvalRunner（naive vs hybrid_rerank）
```

### 3.1 组件

| 类型 | 职责 |
|------|------|
| `RagQualityApplication` + Listener | Boot；Chat 配置桥接 |
| `RagQualityProperties` | topK、hybrid、rerank、refuseThreshold |
| `HashEmbeddingModel` | 无 Embedding Key 时回退 |
| `KeywordIndex` | 倒排 + 关键词检索 |
| `LocalReranker` | 教学重排 |
| `HybridRetrievalService` | 三模式检索 |
| `DocumentIngestService` | 切分入库；重建 KeywordIndex |
| Controllers | ingest / search / chat / eval |
| `EvalService` | 跑题集、打指标 |

### 3.2 API

- `POST /api/rag/ingest?rebuild=true`
- `POST /api/rag/search` `{query, topK?, mode}`
- `POST /api/chat` `{message, mode?}` → `{answer, refused, citations, mode}`
- `POST /api/rag/eval` → 对比报表 JSON

### 3.3 拒答

检索后若无命中，或最高分 &lt; `rag.refuse-score-threshold`，则 **不调用** Chat 模型，直接返回拒答文案与 `refused=true`。

## 4. 非目标

Hybrid 生产优化、远程 Rerank、改 W8、W10 Tool 拼装、Spring AI 2.0。
