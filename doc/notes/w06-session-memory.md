# 会话记忆（Week 6）

> 验收：同 session 多轮可引用；换 session 不串话；能说清短记忆 vs 长记忆与摘要取舍。

## 短记忆 vs 长记忆

| 类型 | 机制 | 本仓库实现 | 适用 |
|------|------|------------|------|
| **短记忆** | 滑动窗口，保留最近 N 条消息 | `MessageWindowChatMemory`，`maxMessages=20` | 多轮追问、上下文连贯 |
| **长记忆** | 摘要压缩 / Redis / DB 持久化 | 本周未做 | 跨会话、超长对话、重启不丢 |

短记忆实现简单、延迟低，但窗口外信息会被丢弃；长记忆可跨进程/跨天保留，但引入存储成本、摘要失真与一致性维护。

## 摘要压缩：为何本周不做

| 收益 | 代价 |
|------|------|
| 窗口外信息以摘要形式保留 | 额外 LLM 调用（成本 + 延迟） |
| 理论上可撑更长对话 | 摘要可能丢细节或产生幻觉 |
| | 需定义触发时机（条数/ token 阈值）与合并策略 |

Week 6 优先验证 **session 隔离 + 窗口内多轮引用**；摘要与外部存储留给后续迭代，避免变量干扰验收。

## sessionId 与 `CONVERSATION_ID` 隔离

- API 请求体带 `sessionId`；Controller 校验非空，否则 400。
- 调用链：`.advisors(a -> a.param(ChatMemory.CONVERSATION_ID, sessionId))`。
- `MessageWindowChatMemory` 按 `conversationId` 分桶存消息；不同 `sessionId` 互不读写。
- 响应回写同一 `sessionId`，便于客户端关联多轮。

## Spring AI vs LangChain4j（Memory 一行对照）

| 概念 | Spring AI（W6 主线） | LangChain4j（概念对照） |
|------|----------------------|-------------------------|
| 短记忆 | `MessageWindowChatMemory` + `MessageChatMemoryAdvisor` | `MessageWindowChatMemory` + `ChatMemoryProvider` |

两者都是「按会话 ID 分桶 + 滑动窗口」；Spring AI 通过 Advisor 挂到 `ChatClient`，LangChain4j 通过 `AiServices` 的 memory 参数注入。

## 模块与命令

| 项 | 说明 |
|----|------|
| 模块 | `modules/06-session-memory` |
| 端口 | **8086** |
| 端点 | `POST /api/chat` |
| 包前缀 | `com.zfjbkc.session` |

```bash
mvn -s .mvn/local-settings.xml -pl modules/06-session-memory -am test
mvn -s .mvn/local-settings.xml -pl modules/06-session-memory -am install -DskipTests
mvn -s .mvn/local-settings.xml -pl modules/06-session-memory spring-boot:run
```

## 验收 curl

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
