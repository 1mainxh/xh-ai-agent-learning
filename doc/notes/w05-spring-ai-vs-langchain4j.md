# Spring AI vs LangChain4j（Week 5）

> 验收：能说清「为什么主选 Spring AI」（结合 Spring 背景）。

## 对照表

| 维度 | Spring AI（W4） | LangChain4j（W5） |
|------|-----------------|-------------------|
| 入口抽象 | `ChatClient` | `AiServices` + 业务接口 |
| 工具声明 | `@Tool` + `defaultTools(obj)` | `@Tool` + `.tools(obj)` |
| 与 Spring | Boot starter 一等公民 | 可纯库使用，Boot 需自行拼 |
| 生态重心 | Spring 企业栈、可观测/安全易接 | LLM 原语「库化」、多集成面广 |
| 上手（本仓库） | 需环境监听器桥接配置 | `OpenAiChatModel.builder` 更直 |
| 社区 | Spring 官方叙事 | 独立开源，文档偏教程 |

## 第三极：手写循环（W3）

W3 自己解析 `tool_call`/`final`；W4/W5 把 tool loop 藏进框架。面试可讲：先手写建立心智，再框架提效。

## Memory / RAG 对应物（本周不实现）

| 概念 | Spring AI | LangChain4j |
|------|-----------|-------------|
| 短记忆 | ChatMemory Advisor 等 | `ChatMemory` / `MessageWindowChatMemory` |
| RAG | Advisor + VectorStore | `ContentRetriever` / `RetrievalAugmentor` |

留给 Week6+。

## 为什么主选 Spring AI

1. 已有约 6 年 Java/Spring 背景，Boot 运维、配置、测试、拦截器心智可复用。
2. 目标岗位偏「企业内 LLM 应用工程」，与 Spring 生态粘合成本更低。
3. LangChain4j 作为**辅线对照**：理解库式抽象、面试对比谈资；主线交付仍走 Spring AI。

## 本周命令

```bash
mvn -s .mvn/local-settings.xml -pl modules/05-langchain4j-tools -am test
mvn -s .mvn/local-settings.xml -pl modules/05-langchain4j-tools exec:java
```
