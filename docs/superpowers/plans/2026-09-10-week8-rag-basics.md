# Week 8 RAG Basics Implementation Plan

> **For agentic workers:** Execute task-by-task. Steps use checkbox syntax for tracking.

**Goal:** 新增 `modules/08-rag-basics`：Markdown 切分、Embedding、SimpleVectorStore、检索 API、QuestionAnswerAdvisor 注入 ChatClient。

**Architecture:** 独立 Boot 模块（端口 8088）。Chat 用 `llm-settings.json`（DeepSeek）；Embedding 用 `rag.embedding.*` 或 Hash 回退。

**Tech Stack:** Java 17、Spring Boot 3.4.5、Spring AI 1.0.1、JUnit 5、MockMvc。

## Global Constraints

- 规格：`docs/superpowers/specs/2026-09-10-week8-rag-basics-design.md`
- **不修改** W6/W7 业务代码
- 端口 **8088**
- 中文 Javadoc；`mvn -s .mvn/local-settings.xml ...`
- 不做：Hybrid、Rerank、PGVector、摘要长记忆、Spring AI 2.0

## File Structure

| 路径 | 职责 |
|------|------|
| `pom.xml` | 注册模块 |
| `modules/08-rag-basics/pom.xml` | web + openai + advisors-vector-store + vector-store |
| `.../RagApplication.java` | 启动 |
| `.../LlmSettingsEnvironmentListener.java` | Chat 配置桥接 |
| `.../config/RagProperties.java` | rag.* |
| `.../config/RagConfig.java` | Embedding / VectorStore / ChatClient |
| `.../embedding/HashEmbeddingModel.java` | 确定性假向量 |
| `.../ingest/DocumentIngestService.java` | 切分入库落盘 |
| `.../web/*Controller` + DTO | ingest / search / chat |
| `application.yml` | 8088 + rag.* |
| 测试 + README + w08 笔记 + 记忆回写 | |

---

### Task 1: Spec/Plan（本文件 + design）— done in session

### Task 2: 模块脚手架 + 核心服务 + API + 测试 + 文档

实现全部组件，验证：

```bash
mvn -s .mvn/local-settings.xml -pl modules/08-rag-basics -am test
```
