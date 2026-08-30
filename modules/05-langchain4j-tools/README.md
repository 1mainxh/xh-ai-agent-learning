# 05-langchain4j-tools（Week 5）

LangChain4j **AiServices** + `@Tool` 复刻 Week4 Chat + Tools，无 Spring Boot。

## 能力

- `AiServices` 接口 `Assistant.chat()` + `DemoTools`（`getCurrentDateTime`、`readDoc`）
- 配置复用：仓库根 `config/llm-settings.json` → `OpenAiChatModel`
- 工具入口打 `[tool-call]` / `[tool-result]` 日志，便于验收

## 运行

```bash
# 单测
mvn -s .mvn/local-settings.xml -pl modules/05-langchain4j-tools -am test

# 交互演示（需 config/llm-settings.json）
mvn -s .mvn/local-settings.xml -pl modules/05-langchain4j-tools -am exec:java
```

自定义问题：

```bash
mvn -s .mvn/local-settings.xml -pl modules/05-langchain4j-tools -am exec:java -Dexec.args='现在几点？'
```

观察控制台是否出现 `[tool-call] getCurrentDateTime` / `[tool-call] readDoc`。

## 与 Week4 对照

| 项 | Week4（Spring AI） | Week5（LangChain4j） |
|----|--------------------|----------------------|
| 框架入口 | `ChatClient` | `AiServices` + `Assistant` 接口 |
| 运行方式 | Boot 服务 `:8084` | `exec:java` 命令行 |
| 工具注解 | `@Tool`（Spring AI） | `@Tool`（LangChain4j） |
| HTTP | `POST /api/chat` | 无（纯库演示） |

更完整对比见 [`doc/notes/w05-spring-ai-vs-langchain4j.md`](../../doc/notes/w05-spring-ai-vs-langchain4j.md)。
