# Week 4 笔记：Spring AI 入门

> 目标：在 Spring Boot 里跑通 Chat + Tool Calling，并对照 Week3 手写循环。

## 本周代码

- 模块：`modules/04-spring-ai-tools`
- 入口：`SpringAiToolsApplication`（端口 8084）
- 接口：`POST /api/chat`
- 工具：`DemoTools#getCurrentDateTime`、`DemoTools#readDoc`

## 关键抽象

| Spring AI | 作用 | Week3 对应心智 |
|-----------|------|----------------|
| `ChatClient` | 高级对话 API | `MiniAgentLoop` 的外壳 |
| `@Tool` / `@ToolParam` | 声明工具与参数 | `Tool#name/description/execute` |
| `defaultTools(...)` | 注册工具给模型 | `ToolRegistry` |
| 内部 tool call 循环 | 模型要工具 → 执行 → 回灌 | 手写 for 循环 |

## 配置桥接

`LlmSettingsEnvironmentListener` 读取 `config/llm-settings.json`，注入：

- `spring.ai.openai.api-key`
- `spring.ai.openai.base-url`
- `spring.ai.openai.chat.options.model`

因此不必把密钥写进 `application.yml`。

## 验收清单

- [ ] 服务能启动
- [ ] `/api/chat` 可调用
- [ ] 日志出现 `[tool-call]`
- [ ] 能说清「为何先学手写再学框架」

## 命令

```bash
mvn -s .mvn/local-settings.xml -pl modules/04-spring-ai-tools -am test
mvn -s .mvn/local-settings.xml -pl modules/04-spring-ai-tools spring-boot:run
```
