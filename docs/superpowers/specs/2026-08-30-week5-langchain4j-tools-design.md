# Week 5 — LangChain4j 对照模块设计

**日期**：2026-08-30  
**模块**：`modules/05-langchain4j-tools`  
**状态**：已口头确认入口方案 A；待用户审阅本规格后进入实现计划

## 1. 背景与目标

对照学习计划 Week 5「LangChain4j 对照（辅线）」：

- **目标**：理解另一套 Java LLM 抽象，面试能对比 Spring AI vs LangChain4j。
- **实操**：用 LangChain4j **复刻 Week 4 最小能力**（Chat + 至少 2 个工具），不必做 UI。
- **产出**：一页对比笔记 `doc/notes/w05-spring-ai-vs-langchain4j.md`。
- **验收**：能说清「为什么主选 Spring AI」（结合 Spring 背景）。

## 2. 已确认决策

| 决策 | 选择 | 理由 |
|------|------|------|
| 入口形态 | **A：纯库 `main` + `exec:java`** | 突出 LangChain4j「库化」；对比 W4 Boot 更鲜明 |
| 抽象层级 | **AiServices + `@Tool`** | 对齐官方教程，与 W4 高层 Chat+Tools 对位 |
| 工具能力 | 对齐 W4：`getCurrentDateTime`、`readDoc` | 同一场景，便于横向对比 |
| 配置 | 复用 `config/llm-settings.json` + `LlmSettingsLoader` | 不引入第二套密钥源 |
| 非目标 | 无 REST、无持久 Memory、无 RAG 深挖、不升 Spring AI 2.0 | 计划与项目记忆边界 |

## 3. 架构

```text
LangChain4jToolsApp (main)
        │
        ▼
LangChain4jFactory
        │  LlmSettingsLoader → OpenAiChatModel (baseUrl/apiKey/model)
        │  AiServices.builder(Assistant).chatModel(...).tools(DemoTools).build()
        ▼
Assistant.chat(userMessage)
        │
        ├──► LLM (DeepSeek OpenAI 兼容)
        └──► DemoTools (@Tool 方法，框架自动 tool loop)
```

### 3.1 组件清单

| 类型 | 职责 |
|------|------|
| `com.zfjbkc.lc4j.Assistant` | AiServices 接口；`String chat(String userMessage)`；可加 `@SystemMessage` |
| `com.zfjbkc.lc4j.tool.DemoTools` | `@Tool` + `@P`：时间查询、读 `doc/` 前缀；打 `[tool-call]` / `[tool-result]` 日志 |
| `com.zfjbkc.lc4j.LangChain4jFactory` | 装配 ChatModel 与 Assistant |
| `com.zfjbkc.lc4j.LangChain4jToolsApp` | 演示入口：默认 1～2 条 prompt，或接受命令行参数作为用户问题 |

### 3.2 依赖

- 模块依赖：`01-hello-llm`
- 库：`dev.langchain4j:langchain4j`、`dev.langchain4j:langchain4j-open-ai`（实现时锁定当前稳定版到父 POM `dependencyManagement`）
- 构建：`maven-compiler-plugin`、`maven-surefire-plugin`、`exec-maven-plugin`
- **不**引入 Spring Boot / Spring AI

### 3.3 工具行为（对齐 W4）

- `getCurrentDateTime(timezone?)`：IANA 时区可空；非法时区返回可读错误串。
- `readDoc(path)`：相对 `doc/`；规范化后必须仍在 `doc/` 下；截断长度默认 800；缺失/越界返回可读错误串。
- 仓库根目录解析：与 W3/W4 一致（从工作目录或已知相对路径定位含 `config/llm-settings.json` / `doc/` 的根）。

## 4. 数据流与错误处理

1. 启动时加载 `config/llm-settings.json`；缺失或无效则快速失败并打印明确信息。
2. 用户消息进入 `Assistant.chat`；若模型发起 tool call，由 LangChain4j 解析参数并调用对应方法，再回灌模型直至最终文本。
3. 工具内部失败以字符串结果返回给模型（不抛未捕获异常打断整个进程，除非配置/IO 致命错误）。
4. 演示结束后进程退出码 0；配置失败非 0。

## 5. 测试

- `DemoToolsTest`：合法读文件、路径越界、空 path、时区无效（不依赖真实 LLM）。
- 可选：`LangChain4jFactory` 装配冒烟（若需真实密钥则标记为手动/集成，默认 CI 只跑工具单测）。

## 6. 文档产出

| 文件 | 内容 |
|------|------|
| `modules/05-langchain4j-tools/README.md` | 依赖、运行命令、与 W4 对照一句话 |
| `doc/notes/w05-spring-ai-vs-langchain4j.md` | 抽象、生态、上手成本、社区、为何主选 Spring AI；可点名 Memory/RAG 对应物但不实现 |
| `doc/memory/PROJECT_MEMORY.md` + `.cursor/rules/project-memory.mdc` | 完成后回写进度（实现阶段末尾） |

## 7. 验收清单

- [ ] `mvn -s .mvn/local-settings.xml -pl modules/05-langchain4j-tools -am test` 通过
- [ ] `exec:java` 能对「现在几点 / 读某篇笔记」触发工具日志并给出合理回答
- [ ] 对比笔记存在且能支撑口头选型理由

## 8. 范围外（明确不做）

- HTTP / Spring Boot 薄壳
- `ChatMemory` 持久化或多轮 session API（留给 Week 6）
- RAG / Embedding / Vector Store 实现
- 与 W4 完全相同的 curl 验收路径

---

*本规格对应用户确认的设计：入口 A + AiServices/@Tool 最小复刻。*
