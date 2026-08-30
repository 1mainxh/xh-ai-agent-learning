# 项目记忆（截至 Week 4 → 对接 Week 5）

> 用途：给后续会话 / Agent 快速恢复上下文。  
> 更新节奏：每完成一周模块后回写本节。

## 1. 项目定位

| 项 | 内容 |
|----|------|
| 仓库 | `ai-agent-learing` → GitHub `1mainxh/xh-ai-agent-learning` |
| 目标 | Java 6 年经验转岗 AI Agent / LLM 应用工程 |
| 路线 | 方案 2：约 18 周；每周 5–8h；**Java 主线**（Spring AI 为主，LangChain4j 对照） |
| 当前进度 | Week 1–4 ✅；下一步 **Week 5：LangChain4j 对照** |
| 分支 | `cursor/week1-hello-llm-and-config` |

## 2. 已完成模块

| 周 | 模块 | 一句话 |
|----|------|--------|
| W1 | `01-hello-llm` | OpenAI 兼容 sync/stream + `config/llm-settings.json` + Fastjson2 |
| W2 | `02-structured-output` | 结构化 JSON 契约 + 校验重试 + 温度评测 |
| W3 | `03-mini-agent-loop` | 手写伪 Agent：`tool_call`/`final` + 本地工具 |
| W4 | `04-spring-ai-tools` | Spring Boot 3.4.5 + Spring AI 1.0.1：`ChatClient` + `@Tool`，`POST /api/chat:8084` |

## 3. 架构决策（累积）

1. 多模块 Maven；优先依赖上周，暂不抽 `00-core`。  
2. LLM 配置外置 `config/llm-settings.json`；密钥不入库。  
3. JSON 统一 Fastjson2。  
4. 结构化契约 + 本地校验（W2/W3）；框架侧用 `@Tool` 描述（W4）。  
5. modules 公共 API 中文 Javadoc。  
6. 路径：先手写循环（W3）→ Spring AI（W4）→ LangChain4j 对照（W5）。  
7. W4 选型 **Spring AI 1.0.1 + Boot 3.4**（匹配 Java 17）；Spring AI 2.0/Boot 4 留待评估。

## 4. 可复用积木（Week 5 直接用）

| 积木 | 来自 | Week 5 怎么用 |
|------|------|----------------|
| `LlmSettingsLoader` / `config/llm-settings.json` | W1 | LangChain4j OpenAI 兼容 ChatModel 同样读这份配置 |
| `DemoTools` 能力（时间 + 读 doc） | W4 | 用 LangChain4j `@Tool` / 工具方法复刻同等能力 |
| `ChatClient` + `defaultTools` 心智 | W4 | 对照 AiServices / tools 注册方式 |
| W3 手写循环 | W3 | 对比笔记第三极：手写 vs Spring AI vs LangChain4j |

## 5. Week 5 目标快照（学习计划对齐）

**目标**：理解另一套 Java 抽象，面试能对比框架。

**实操**：

- 模块建议名：`modules/05-langchain4j-tools`
- 用 LangChain4j **复刻 Week4 最小能力**（Chat + 至少 2 个工具；不必做花哨 UI）
- 配置继续走 DeepSeek OpenAI 兼容端点
- 产出：`doc/notes/w05-spring-ai-vs-langchain4j.md` 对比表

**对比维度（预埋）**：

| 维度 | Spring AI（已学） | LangChain4j（本周） |
|------|-------------------|---------------------|
| 入口抽象 | `ChatClient` | `AiServices` / `ChatLanguageModel` |
| 工具声明 | `@Tool` + `defaultTools(obj)` | `@Tool` / `ToolSpecification` 等 |
| 与 Spring 集成 | Boot starter 一等公民 | 可独立或自行拼 Boot |
| 生态重心 | Spring 企业栈 | LLM 应用原语更「库化」 |
| 你为何主选 Spring AI | 结合 6 年 Java/Spring 背景写清 | — |

**验收**：能口头讲清「为什么主选 Spring AI」。

**非目标**：本周不做 RAG 深挖、不做持久 Memory（留给 W6）、不升级 Spring AI 2.0。

## 6. Week 5 建议设计要点

1. 依赖：`langchain4j` + `langchain4j-open-ai`（版本在搭建时查当前稳定版）。  
2. 复用 `LlmSettingsLoader`，构造 OpenAI 兼容模型（baseUrl/apiKey/model）。  
3. 工具对齐 W4：`getCurrentDateTime`、`readDoc`（同样限制 `doc/`）。  
4. 入口可以是 `main`/简易 HTTP，**不必**再起一套完整 Boot Web（计划写「不必做 UI」）；若用 Boot 仅作薄壳亦可。  
5. 笔记必须写：抽象差异、上手成本、与 Spring 背景的选型理由。

## 7. 常用路径

```text
modules/04-spring-ai-tools/          # W4 对照基准
doc/notes/w04-spring-ai-tools.md
doc/memory/PROJECT_MEMORY.md
config/llm-settings.json             # 勿提交
.cursor/rules/chinese-comments.mdc
.cursor/rules/project-memory.mdc
```

## 8. 下次会话开场提示（可复制）

```text
继续 ai-agent-learing：已完成 Week1–Week4。
请按学习计划与 doc/memory/PROJECT_MEMORY.md 搭建 Week5：
modules/05-langchain4j-tools —— 用 LangChain4j 复刻 Chat + Tools（时间/读 doc），
产出 Spring AI vs LangChain4j 对比笔记，遵守中文注释，复用 config/llm-settings.json。
先给简要设计再实现。
```

---

*最后更新：2026-08-30（Week 4 提交前，对接 Week 5）*
