# 项目记忆（截至 Week 6 → 对接 Week 7）

> 用途：给后续会话 / Agent 快速恢复上下文。  
> 更新节奏：每完成一周模块后回写本节。

## 1. 项目定位

| 项 | 内容 |
|----|------|
| 仓库 | `ai-agent-learing` → GitHub `1mainxh/xh-ai-agent-learning` |
| 目标 | Java 6 年经验转岗 AI Agent / LLM 应用工程 |
| 路线 | 方案 2：约 18 周；每周 5–8h；**Java 主线**（Spring AI 为主，LangChain4j 对照） |
| 当前进度 | Week 1–6 ✅；下一步 **Week 7：可观测与失败处理** |
| 分支 | `cursor/week1-hello-llm-and-config` |

## 2. 已完成模块

| 周 | 模块 | 一句话 |
|----|------|--------|
| W1 | `01-hello-llm` | OpenAI 兼容 sync/stream + `config/llm-settings.json` + Fastjson2 |
| W2 | `02-structured-output` | 结构化 JSON 契约 + 校验重试 + 温度评测 |
| W3 | `03-mini-agent-loop` | 手写伪 Agent：`tool_call`/`final` + 本地工具 |
| W4 | `04-spring-ai-tools` | Spring Boot 3.4.5 + Spring AI 1.0.1：`ChatClient` + `@Tool`，`POST /api/chat:8084` |
| W5 | `05-langchain4j-tools` | LangChain4j 1.19.0：`AiServices` + `@Tool`，`exec:java`；笔记 `w05-spring-ai-vs-langchain4j.md` |
| W6 | `06-session-memory` | `MessageWindowChatMemory` + Advisor，`POST /api/chat:8086` + `sessionId`；笔记 `w06-session-memory.md` |

## 3. 架构决策（累积）

1. 多模块 Maven；优先依赖上周，暂不抽 `00-core`。  
2. LLM 配置外置 `config/llm-settings.json`；密钥不入库。  
3. JSON 统一 Fastjson2。  
4. 结构化契约 + 本地校验（W2/W3）；框架侧用 `@Tool` 描述（W4/W5）。  
5. modules 公共 API 中文 Javadoc。  
6. 路径：先手写循环（W3）→ Spring AI（W4）→ LangChain4j 对照（W5）→ 会话记忆（W6）。  
7. W4 选型 **Spring AI 1.0.1 + Boot 3.4**（匹配 Java 17）；Spring AI 2.0/Boot 4 留待评估。  
8. W5 用**纯库 `main` + `exec:java`**（无 Boot Web），突显「库 vs 框架」对比；配置仍复用 `LlmSettingsLoader`。  
9. W6 新建独立模块 `06-session-memory`（端口 8086），不修改 W4；Memory 用进程内 `MessageWindowChatMemory`（窗口 20），`sessionId` 映射 `ChatMemory.CONVERSATION_ID`。

## 4. 可复用积木（Week 7 直接用）

| 积木 | 来自 | Week 7 怎么用 |
|------|------|----------------|
| `ChatClient` + Advisor 链 | W6 | 在 Advisor 或拦截层加 traceId、耗时、token 统计 |
| `POST /api/chat` + `sessionId` | W6 | 日志脱敏时保留 sessionId/traceId，隐藏 message 全文 |
| `DemoTools` | W4/W6 | 人为制造工具失败，验证降级话术 |
| 单测骨架 | W6 | `ChatControllerTest` / `ChatMemoryIsolationTest` 扩展观测断言 |
| W6 笔记 Memory 行 | W6 | 短记忆已落地；长记忆/摘要仍非 Week 7 范围 |

## 5. Week 7 目标快照（学习计划对齐）

**目标**：具备「能上线讨论」的工程细节。

**实操**：

- Prompt/响应日志脱敏、traceId 贯穿
- token 用量统计、超时、熔断、降级话术
- 基础指标：调用次数、耗时、失败率、tool 命中率
- 产出「线上故障演练」清单（超时、工具失败、模型 5xx）

**验收**：

- 人为制造工具失败，系统有可读降级，而不是堆栈甩给用户
- 日志可关联 traceId / sessionId，敏感字段已脱敏

**非目标**：本周不做 RAG、不做摘要长记忆、不升级 Spring AI 2.0。

## 6. Week 7 建议设计要点

1. 入口：延续 W6 `06-session-memory` 的 `POST /api/chat`，在 Web 层或 Advisor 加观测。  
2. 日志：message/answer 截断或哈希；保留 sessionId、traceId、耗时、token。  
3. 失败：工具异常 → 结构化降级响应；模型 5xx/超时 → 重试或友好提示。  
4. 指标：先用日志 + 简单计数器，Micrometer/Actuator 作为可选加分。  
5. 单测：至少覆盖「工具失败降级」与「空白参数 400」两条路径。

## 7. 常用路径

```text
modules/06-session-memory/           # W6 主线（Week7 扩展基准）
modules/05-langchain4j-tools/        # W5 对照
modules/04-spring-ai-tools/        # W4 无状态 Tool 基准
doc/notes/w06-session-memory.md
doc/notes/w05-spring-ai-vs-langchain4j.md
doc/memory/PROJECT_MEMORY.md
config/llm-settings.json             # 勿提交
.cursor/rules/chinese-comments.mdc
.cursor/rules/project-memory.mdc
```

## 8. 下次会话开场提示（可复制）

```text
继续 ai-agent-learing：已完成 Week1–Week6。
请按学习计划与 doc/memory/PROJECT_MEMORY.md 搭建 Week7：
在 06-session-memory 模块加可观测与失败处理（traceId、日志脱敏、超时/降级）。
遵守中文注释，复用 config/llm-settings.json 与 W6 ChatClient + Memory 结构。
先给简要设计再实现。
```

---

*最后更新：2026-09-08（Week 6 完成，对接 Week 7）*
