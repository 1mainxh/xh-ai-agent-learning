# 项目记忆（截至 Week 3）

> 用途：给后续会话 / Agent 快速恢复上下文。  
> 更新节奏：每完成一周模块后回写本节。

## 1. 项目定位

| 项 | 内容 |
|----|------|
| 仓库 | `ai-agent-learing` → GitHub `1mainxh/xh-ai-agent-learning` |
| 目标 | Java 6 年经验转岗 AI Agent / LLM 应用工程 |
| 路线 | 方案 2：约 18 周；每周 5–8h；**Java 主线**（Spring AI 为主，LangChain4j 对照） |
| 当前进度 | Week 1 ✅、Week 2 ✅、Week 3 ✅；下一步 **Week 4：Spring AI 入门** |
| 分支 | `cursor/week1-hello-llm-and-config` |

## 2. 已完成模块

### Week 1 — `modules/01-hello-llm`
OpenAI 兼容 sync/stream；`config/llm-settings.json`；Fastjson2；`OpenAiCompatibleChatClient`。

### Week 2 — `modules/02-structured-output`
结构化 JSON + schema 校验 + 失败回灌重试 + 温度评测；中文 Javadoc 约定。

### Week 3 — `modules/03-mini-agent-loop`
手写伪 Agent 循环：动作 JSON（`tool_call`/`final`）→ 本地工具（`now`/`calc`/`read_doc`）→ 观察 → 再决策；`maxSteps` + 白名单护栏；对比笔记 `doc/notes/w03-agent-paradigm.md`。

## 3. 架构决策（简版 ADR）

1. 多模块 Maven；优先依赖上周，暂不抽 `00-core`。  
2. LLM 配置外置；密钥不入库。  
3. JSON 统一 Fastjson2。  
4. 结构化契约 + 本地校验 + 错误回灌（W2/W3 共用思路）。  
5. modules 公共 API 中文 Javadoc。  
6. Agent 循环无框架手写；Week4 再引入 Spring AI（对照「手写 vs 框架」）。

## 4. 可复用积木（Week 4 直接用）

| 积木 | 来自 | Week 4 怎么用 |
|------|------|----------------|
| OpenAI 兼容调用与配置 | W1 | 对照 Spring AI ChatClient |
| 结构化输出 + 校验重试 | W2 | 对照 Advisor / 结构化输出 |
| Tool 白名单 + Agent 循环心智 | W3 | 对照 Spring AI Tool/Function 注册 |

## 5. Week 4 目标快照

Spring Boot + Spring AI：Chat + Tool Calling；至少 2 个工具可调用并在日志看到 tool call。

## 6. 常用路径

```text
modules/01-hello-llm/
modules/02-structured-output/
modules/03-mini-agent-loop/
doc/notes/w03-agent-paradigm.md
doc/memory/PROJECT_MEMORY.md
.cursor/rules/chinese-comments.mdc
.cursor/rules/project-memory.mdc
```

## 7. 下次会话开场提示

```text
继续 ai-agent-learing：已完成 Week1–Week3。
请按学习计划搭建 Week4 Spring AI 入门模块：
ChatClient + Tool Calling，复用既有配置约定，遵守中文注释。
先给简要设计再实现。
```

---

*最后更新：2026-08-23（Week 3 完成后）*
