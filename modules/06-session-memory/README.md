# 06-session-memory（Week 6）

Spring Boot + Spring AI：`ChatClient` + 会话级 `ChatMemory`（按 `sessionId` 隔离）。

对照 Week 4 无状态 Tool 调用——本周在同一工具能力上加上多轮记忆。

## 能力

- `MessageWindowChatMemory` + `MessageChatMemoryAdvisor`：同一 `sessionId` 可引用前几轮
- REST：`POST /api/chat`，body `{"sessionId":"...","message":"..."}`，响应回写同一 `sessionId`
- 工具对齐 W4：`getCurrentDateTime`、`readDoc`
- 配置复用：仓库根 `config/llm-settings.json` → `spring.ai.openai.*`

## 技术选型

| 项 | 版本/说明 |
|----|-----------|
| Java | 17（与仓库一致） |
| Spring Boot | 3.4.5 |
| Spring AI | 1.0.1 |
| 端口 | **8086** |
| Memory | 进程内滑动窗口，最多 20 条 |

## 运行

```bash
# 单测
mvn -s .mvn/local-settings.xml -pl modules/06-session-memory -am test

# 启动（需 config/llm-settings.json）
mvn -s .mvn/local-settings.xml -pl modules/06-session-memory -am install -DskipTests
mvn -s .mvn/local-settings.xml -pl modules/06-session-memory spring-boot:run
```

### 同 session 多轮（应能记住名字）

```bash
curl -s http://localhost:8086/api/chat \
  -H 'Content-Type: application/json' \
  -d '{"sessionId":"s1","message":"我叫小明"}'

curl -s http://localhost:8086/api/chat \
  -H 'Content-Type: application/json' \
  -d '{"sessionId":"s1","message":"我刚才说我叫什么？"}'

curl -s http://localhost:8086/api/chat \
  -H 'Content-Type: application/json' \
  -d '{"sessionId":"s1","message":"再用一句话介绍我"}'
```

### 跨 session（不应串话）

```bash
curl -s http://localhost:8086/api/chat \
  -H 'Content-Type: application/json' \
  -d '{"sessionId":"s2","message":"我叫什么？"}'
```

`s2` 不应答出「小明」。空白 `sessionId` / `message` 返回 400。
