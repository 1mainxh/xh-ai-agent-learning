# Week 9 RAG Quality Implementation Plan

> Execute task-by-task. Spec: `docs/superpowers/specs/2026-09-11-week9-rag-quality-design.md`

**Goal:** `modules/09-rag-quality` — Hybrid(RRF) + LocalReranker + 引用/拒答 Chat + 评测对比。

**Tech:** Java 17、Boot 3.4.5、Spring AI 1.0.1、端口 8089。

## Constraints

- 不修改 `08-rag-basics` 业务源码
- 中文 Javadoc；`mvn -s .mvn/local-settings.xml -pl modules/09-rag-quality -am test`
- 不做远程 Rerank / 生产向量库 / Spring AI 2.0

## File Structure

| 路径 | 职责 |
|------|------|
| `pom.xml` + `modules/09-rag-quality/pom.xml` | 模块注册 |
| `.../retrieval/KeywordIndex.java` | 倒排 |
| `.../retrieval/LocalReranker.java` | 本地重排 |
| `.../retrieval/SearchMode.java` | naive/hybrid/hybrid_rerank |
| `.../retrieval/HybridRetrievalService.java` | 三模式 |
| `.../ingest/DocumentIngestService.java` | 入库 + 重建关键词索引 |
| `.../eval/EvalService.java` | 评测 |
| `.../web/*` | API |
| `eval/questions.json` | ≥20 题 |
| README + `doc/notes/w09-rag-quality.md` + 记忆回写 | |

## Tasks

1. 脚手架 + 配置 + Embedding/VectorStore  
2. KeywordIndex / RRF / LocalReranker + 单测  
3. Ingest + Search/Chat/Eval API  
4. 评测题集 + 笔记 + PROJECT_MEMORY  

验证：`mvn -s .mvn/local-settings.xml -pl modules/09-rag-quality -am test`
