# 04-spring-ai-tools（Week 4）

Spring Boot + Spring AI 入门：ChatClient + Tool Calling。

对照 Week3「手写伪 Agent 循环」——本周把工具往返交给框架。

## 能力

- `ChatClient` + `@Tool`：`getCurrentDateTime`、`readDoc`
- REST：`POST /api/chat`，body `{"message":"..."}`
- 配置复用：仓库根 `config/llm-settings.json` → `spring.ai.openai.*`
- 工具入口打 `[tool-call]` / `[tool-result]` 日志，便于验收

## 技术选型

| 项 | 版本/说明 |
|----|-----------|
| Java | 17（与仓库一致） |
| Spring Boot | 3.4.5 |
| Spring AI | 1.0.1（2.0 需 Boot 4 / 更高 JDK，本周先稳） |
| 模型接入 | OpenAI 兼容（DeepSeek） |

## 运行

```bash
# 单测
mvn -s .mvn/local-settings.xml -pl modules/04-spring-ai-tools -am test

# 启动（需 config/llm-settings.json）
mvn -s .mvn/local-settings.xml -pl modules/04-spring-ai-tools -am install -DskipTests
mvn -s .mvn/local-settings.xml -pl modules/04-spring-ai-tools spring-boot:run
```

调用示例：

```bash
curl -s http://localhost:8084/api/chat \
  -H 'Content-Type: application/json' \
  -d '{"message":"Asia/Shanghai 现在几点？并摘要 doc/notes/w03-agent-paradigm.md 的目标"}'
```

观察控制台是否出现 `[tool-call] getCurrentDateTime` / `[tool-call] readDoc`。

## 与 Week3 对照口述

1. Week3：自己解析动作 JSON、自己跑循环；Week4：`ChatClient` + `ToolCalling` 自动往返。  
2. `@Tool` 描述 ≈ Week3 工具 description；框架负责 schema 暴露给模型。  
3. 仍需安全边界：`readDoc` 继续限制在 `doc/`。
