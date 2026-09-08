# 可观测与失败处理演练清单（Week 7）

> 验收：人为制造工具失败、超时、模型 5xx、熔断开路时，客户端均得 **HTTP 200 + 可读降级文案**（无堆栈）；日志可凭 **traceId** 关联；`/api/metrics` 反映计数变化。

## 模块速查

| 项 | 说明 |
|----|------|
| 模块 | `modules/07-observability` |
| 端口 | **8087** |
| 端点 | `POST /api/chat`、`GET /api/metrics` |
| 包前缀 | `com.zfjbkc.obs` |

```bash
mvn -s .mvn/local-settings.xml -pl modules/07-observability -am test
mvn -s .mvn/local-settings.xml -pl modules/07-observability -am install -DskipTests
mvn -s .mvn/local-settings.xml -pl modules/07-observability spring-boot:run
```

## 降级文案对照（`DegradeMessages`）

| 场景 | `answer` 文案 |
|------|---------------|
| 工具失败 / `force-fail` | 暂时无法完成该工具操作，请稍后重试。如需排查请反馈 traceId。 |
| 模型超时 | 模型响应超时，请稍后重试。 |
| 教学熔断开路 | 服务暂时繁忙（保护中），请稍后重试。 |
| 其它模型/ChatClient 失败 | 助手暂时不可用，请稍后重试。 |

---

## 0. 基线：正常问答 + traceId

```bash
curl -s -D - http://localhost:8087/api/chat \
  -H 'Content-Type: application/json' \
  -H 'X-Trace-Id: drill-ok-1' \
  -d '{"sessionId":"s1","message":"我叫小明"}'
```

**期望**

- HTTP 200；响应体含同一 `sessionId`、`traceId: drill-ok-1`、正常 `answer`
- 响应头 `X-Trace-Id: drill-ok-1`
- 日志：`[chat] traceId=drill-ok-1 ... outcome=ok`；`user=` / `answer=` 仅前 32 字符（`observability.log.max-preview-chars`）

**空白参数 400（仍带 traceId）**

```bash
curl -s http://localhost:8087/api/chat \
  -H 'Content-Type: application/json' \
  -H 'X-Trace-Id: drill-bad-1' \
  -d '{"sessionId":"s1","message":"  "}'
```

---

## 1. 工具失败（`force-fail`）

Controller 在调用 ChatClient **之前**检查 `observability.tools.force-fail=true`，直接降级并记 `toolHits` + `failure`，不依赖模型是否真调工具。

**启动**

```bash
mvn -s .mvn/local-settings.xml -pl modules/07-observability spring-boot:run \
  -Dspring-boot.run.arguments="--observability.tools.force-fail=true"
```

**触发**

```bash
curl -s http://localhost:8087/api/chat \
  -H 'Content-Type: application/json' \
  -H 'X-Trace-Id: drill-tool-1' \
  -d '{"sessionId":"s1","message":"现在几点？"}'
```

**期望**

- HTTP 200；`answer` = 工具失败文案（含「反馈 traceId」）
- body **不含** `Exception`、`at com.` 等堆栈片段
- 日志：`outcome=degraded reason=force_fail`
- 指标：`curl -s http://localhost:8087/api/metrics` → `toolHits` ≥ 1，`failures` 增加

---

## 2. 模型超时

超时由 `observability.timeout.*` → `RestClientCustomizer` 注入（Spring AI 1.0.1 无独立 openai timeout 属性）。演练时将读超时压到极短。

**启动**

```bash
mvn -s .mvn/local-settings.xml -pl modules/07-observability spring-boot:run \
  -Dspring-boot.run.arguments="--observability.timeout.read-millis=1"
```

**触发**（需有效 `config/llm-settings.json`，正常会走真实模型 HTTP）

```bash
curl -s http://localhost:8087/api/chat \
  -H 'Content-Type: application/json' \
  -H 'X-Trace-Id: drill-timeout-1' \
  -d '{"sessionId":"s1","message":"用一句话介绍你自己"}'
```

**期望**

- HTTP 200；`answer` = **模型响应超时，请稍后重试。**
- 日志：`outcome=degraded`，`error=` 含 timeout 相关信息；**完整堆栈只在服务端 ERROR 日志**
- `/api/metrics`：`failures` 增加，`lastLatencyMs` 接近 1ms 量级

**恢复**：去掉 `--observability.timeout.read-millis=1` 重启，或改回默认 60000。

---

## 3. 模型 5xx / 上游不可用

模拟 ChatClient 调用失败（非超时），应返回 **助手暂时不可用，请稍后重试。**

**方式 A（推荐，可逆）**：临时改 `config/llm-settings.json` 的 `baseUrl` 为无效地址或故意错误 key，**勿提交**。

```bash
# 备份后编辑 config/llm-settings.json，例如 baseUrl 指向不存在主机
curl -s http://localhost:8087/api/chat \
  -H 'Content-Type: application/json' \
  -H 'X-Trace-Id: drill-5xx-1' \
  -d '{"sessionId":"s1","message":"你好"}'
```

**期望**

- HTTP 200；`answer` = **助手暂时不可用，请稍后重试。**
- body 无堆栈；日志 `outcome=degraded` + ERROR 详情
- `/api/metrics`：`failures` 增加

**方式 B（单测对照）**：`ChatControllerTest.chat_degradesWhenChatClientThrows_withoutStackInBody` 已覆盖 mock 抛错路径。

**恢复**：还原 `llm-settings.json`。

---

## 4. 教学熔断开路

默认：窗口 20、失败率阈值 50%、开路 30s。演练可缩小窗口便于触发。

**启动（小窗口 + force-fail，连续失败快速开路）**

```bash
mvn -s .mvn/local-settings.xml -pl modules/07-observability spring-boot:run \
  -Dspring-boot.run.arguments="\
--observability.tools.force-fail=true,\
--observability.circuit-breaker.window-size=4,\
--observability.circuit-breaker.failure-rate-threshold=0.5,\
--observability.circuit-breaker.open-millis=30000"
```

**触发**：同一 session 连续 POST **≥3 次**（前 2 次 force-fail 记入失败，第 2 次后失败率达 50% 触发开路；第 3 次起被熔断拦截）

```bash
for i in 1 2 3; do
  curl -s http://localhost:8087/api/chat \
    -H 'Content-Type: application/json' \
    -H "X-Trace-Id: drill-breaker-$i" \
    -d "{\"sessionId\":\"s1\",\"message\":\"probe $i\"}"
  echo
done
```

**期望**

- 最后一次（或开路期间任意次）：HTTP 200；`answer` = **服务暂时繁忙（保护中），请稍后重试。**
- 日志：`outcome=degraded reason=circuit_open`；开路期间 **不再** 调用 ChatClient
- `/api/metrics`：`breakerOpen: true`
- 等待 30s（`open-millis`）后重启或继续请求，熔断应半开恢复

---

## 5. traceId 排查步骤

1. **客户端固定 traceId**：请求头 `X-Trace-Id: drill-xxx`；省略则由服务端生成 UUID，并在响应头与 body 回写。
2. **在响应中确认**：`$.traceId` 与响应头 `X-Trace-Id` 一致。
3. **查服务端日志**（控制台 pattern 含 `[%X{traceId}]`）：

   ```bash
   # 启动日志重定向示例
   mvn -s .mvn/local-settings.xml -pl modules/07-observability spring-boot:run 2>&1 | tee /tmp/obs.log

   grep 'drill-tool-1' /tmp/obs.log
   ```

4. **读 outcome / reason**：
   - `outcome=ok` — 成功
   - `outcome=degraded reason=force_fail` — 工具演练
   - `outcome=degraded reason=circuit_open` — 熔断
   - `outcome=degraded` + ERROR 行 — 模型超时/5xx（看 `error=` 与 cause 链）
5. **关联 session**：同一条日志含 `sessionId=`，便于对照多轮会话。
6. **脱敏确认**：`user=` / `answer=` 仅预览前 N 字符，不含完整敏感正文。
7. **指标快照**：

   ```bash
   curl -s http://localhost:8087/api/metrics
   # {"calls":...,"failures":...,"toolHits":...,"lastLatencyMs":...,"breakerOpen":...}
   ```

---

## 6. 指标端点

```bash
curl -s http://localhost:8087/api/metrics
```

| 字段 | 含义 |
|------|------|
| `calls` | 总调用（成功 + 失败） |
| `failures` | 失败次数 |
| `toolHits` | 工具命中（含 force-fail 路径） |
| `lastLatencyMs` | 最近一次调用耗时 |
| `breakerOpen` | 熔断是否开路 |

---

## 7. 配置开关速查

```yaml
observability:
  log.max-preview-chars: 32
  tools.force-fail: false          # true → Controller 直接工具降级
  circuit-breaker:
    window-size: 20
    failure-rate-threshold: 0.5
    open-millis: 30000
  timeout:
    connect-millis: 10000
    read-millis: 60000
```

CLI 等效：`-Dspring-boot.run.arguments="--observability.tools.force-fail=true"`（可逗号拼接多个 `--key=value`）。

---

## 8. 与 Week 6 的关系

- Week 7 **独立模块** `07-observability`（8087），**未改** `06-session-memory`（8086）。
- 同样使用 `MessageWindowChatMemory`（窗口 20）+ `sessionId`；新增 traceId、日志脱敏、指标、降级与教学熔断。
