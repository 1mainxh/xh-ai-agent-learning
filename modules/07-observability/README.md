# 07-observability（Week 7）

Spring Boot + Spring AI：在 Chat + 进程内 Memory + Tools 上加入 **traceId、日志脱敏、内存指标、工具失败降级、超时与教学熔断**。

对照 Week 6 会话记忆——本周不改 W6 源码，独立模块演练「能上线讨论」的失败处理。

## 能力

- `POST /api/chat`：`{sessionId, message}` → `{sessionId, traceId, answer}`
- `GET /api/metrics`：`calls` / `failures` / `toolHits` / `lastLatencyMs` / `breakerOpen`
- `TraceIdFilter`：请求头 `X-Trace-Id`（空则 UUID）→ MDC `traceId` + 响应头 + 请求属性
- 日志：`message` / `answer` 只打印前 `observability.log.max-preview-chars` 字符
- 降级：**HTTP 200** + 可读 `answer`（无堆栈）；真实异常只进服务端日志
- Memory：进程内 `MessageWindowChatMemory` 窗口 20（无 JDBC）

## 技术选型

| 项 | 版本/说明 |
|----|-----------|
| Java | 17 |
| Spring Boot | 3.4.5 |
| Spring AI | 1.0.1 |
| 端口 | **8087** |
| Memory | `MessageWindowChatMemory` max 20，仅进程内 |
| 超时 | `observability.timeout.*` → `RestClientCustomizer`；并设 `spring.http.client.*`（1.0.1 无 openai 独立 timeout 属性） |

## 配置要点

```yaml
observability:
  log.max-preview-chars: 32
  tools.force-fail: false          # true：Controller 在调用 ChatClient 前直接降级
  circuit-breaker:
    window-size: 20
    failure-rate-threshold: 0.5
    open-millis: 30000
  timeout:
    connect-millis: 10000
    read-millis: 60000
```

配置复用仓库根 `config/llm-settings.json` → `spring.ai.openai.*`。

## 运行

```bash
# 单测
mvn -s .mvn/local-settings.xml -pl modules/07-observability -am test

# 启动（需 config/llm-settings.json）
mvn -s .mvn/local-settings.xml -pl modules/07-observability -am install -DskipTests
mvn -s .mvn/local-settings.xml -pl modules/07-observability spring-boot:run
```

### 正常问答

```bash
curl -s http://localhost:8087/api/chat \
  -H 'Content-Type: application/json' \
  -H 'X-Trace-Id: drill-1' \
  -d '{"sessionId":"s1","message":"我叫小明"}'
```

### 工具失败演练

```bash
mvn -s .mvn/local-settings.xml -pl modules/07-observability spring-boot:run \
  -Dspring-boot.run.arguments="--observability.tools.force-fail=true"
```

再次 `POST /api/chat` 应得到 HTTP 200、`answer` 为降级文案、响应体不含堆栈；日志带同一 `traceId`。

### 指标

```bash
curl -s http://localhost:8087/api/metrics
```

空白 `sessionId` / `message` 返回 400，body 仍含 `traceId`。
