# Week 9 笔记：RAG 进阶（检索质量）

> 模块：`modules/09-rag-quality`（端口 **8089**）

## 1. 相对 Week 8 多了什么

| 能力 | W8 | W9 |
|------|----|----|
| 向量 TopK | ✅ | ✅ `naive` |
| 关键词 | ❌ | ✅ 倒排 `KeywordIndex` |
| 融合 | ❌ | ✅ RRF → `hybrid` |
| 重排 | ❌ | ✅ 本地加权 → `hybrid_rerank` |
| 拒答 | 弱（靠 Prompt） | ✅ 阈值短路，不调 LLM |
| 评测 | 8 题手工 | ✅ `/api/rag/eval` 对比报表 |

## 2. RRF 直观理解

对每个候选文档：`score += 1 / (k + rank)`，在向量榜与关键词榜上累加。  
优点：不必把不同量纲的分数硬对齐；缺点：忽略原始分值强度。

## 3. 本地 Rerank

`final = α * vectorScore + β * overlap(query, doc)`  

教学用，质量低于 Cross-Encoder / 远程 Rerank，但可解释、可单测。

## 4. 评测怎么跑

1. ingest  
2. `POST /api/rag/eval`  
3. 对比 `naive.hitRate` vs `hybridRerank.hitRate`  
4. 看 `details` 里 `hit=false` 的题做错误召回分析

## 5. 一次错误召回分析（模板）

**案例**：查询「项目记忆文件路径？」期望 `PROJECT_MEMORY`。

| 步骤 | 观察 |
|------|------|
| 现象 | `naive` Top1 落到无关笔记；或 hybrid 才命中 |
| 原因假设 | 纯向量对专有文件名弱；关键词「项目记忆」更稳 |
| 证据 | 对比同 query 的 `naive` / `hybrid_rerank` hits |
| 改进 | 元数据加权、文件名入索引、提高 β、或换真 Embedding |

> 实跑后把你的一次真实 case 填进上表，面试可直接讲。

## 6. 非目标

远程 Rerank、生产向量库、改 W8、W10 Tool 拼装。
