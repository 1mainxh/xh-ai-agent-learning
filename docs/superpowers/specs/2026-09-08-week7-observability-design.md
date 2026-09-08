# Week 7 — 可观测与失败处理设计

**日期**：2026-09-08  
**模块**：`modules/07-observability`  
**状态**：已口头确认方案 A + 工程深度方案 1；待用户审阅本规格后进入实现计划

## 1. 背景与目标

对照学习计划 Week 7「可观测与失败处理（工程分水岭）」：

- **目标**：具备「能上线讨论」的工程细节。
- **实操**：traceId、日志脱敏、基础指标、超时与简易熔断、工具失败降级话术。
- **产出**：可运行模块 + `doc/notes/w07-observability-drill.md` 故障演练清单。
- **验收**：人为制造工具失败 → 可读降级（非堆栈）；日志可关联 traceId/sessionId；敏感字段已脱敏。

## 2. 已确认决策

| 决策 | 选择 | 理由 |
|------|------|------|
| 模块落点 | **新模块 `07-observability`** | 每周一模块；保留 W6 为 Memory 对照 |
| 工程深度 | **方案 1**：Filter + 脱敏日志 + 内存指标 + 可控工具失败 + 超时 + 教学版熔断 | 覆盖验收；依赖少 |
| Memory | 进程内 `MessageWindowChatMemory`（窗口 20）即可 | 本周不纠缠持久化 |
| 指标 | 进程内计数器 + `GET /api/metrics` | Micrometer 仅笔记点名 |
| 降级 HTTP | **200 + 可读 `answer` 降级文案**；日志记真实原因 | 避免前端只看到 5xx 堆栈 |
| 非目标 | 无 RAG、无摘要长记忆、无完整 Micrometer、不改 W6、不升 Spring AI 2.0 | 计划边界 |

## 3. 架构

```text
X-Trace-Id? ──► TraceIdFilter ──► MDC + response header
                      │
POST /api/chat { sessionId, message }
                      │
                      ▼
              ChatController
                 │ 校验 / 脱敏日志 / 计时
                 ▼
              ChatClient (+ Memory Advisor + Tools)
                 │
                 ├─ 成功 → { sessionId, traceId, answer }
                 ├─ 工具强制失败 / 模型超时 / 熔断开路
                 │      → 降级话术写入 answer（HTTP 200）
                 └─ 指标：calls / failures / toolHits / latencyMs
```

### 3.1 组件清单

| 类型 | 职责 |
|------|------|
| `ObservabilityApplication` | Boot 入口；注册 `LlmSettingsEnvironmentListener` |
| `LlmSettingsEnvironmentListener` | 注入 openai 配置与 `llm.project-root`（对齐 W6） |
| `TraceIdFilter` | 读/生成 `X-Trace-Id`，写入 MDC 与响应头 |
| `ChatMetrics` | 进程内原子计数：调用、失败、tool 命中、最近耗时 |
| `SimpleCircuitBreaker` | 最近窗口失败率超阈值 → 开路一段时间 |
| `FailingDemoTools` / 扩展 `DemoTools` | 保留时间/读 doc；增加可控失败（配置或专用 `@Tool`） |
| `ObservabilityConfig` | ChatMemory、Advisor、Tools、ChatClient、超时相关选项 |
| `ChatController` | 校验、熔断检查、调用、脱敏日志、降级捕获、回写 traceId |
| `MetricsController` | `GET /api/metrics` |
| `ChatRequest` / `ChatResponse` | `sessionId`+`message` / `sessionId`+`traceId`+`answer` |

### 3.2 依赖与运行

- Boot **3.4.5** + Spring AI **1.0.1**；依赖 `01-hello-llm`
- 端口：**8087**
- 构建：`mvn -s .mvn/local-settings.xml -pl modules/07-observability -am test|spring-boot:run`

### 3.3 API 契约

**请求**

```json
{ "sessionId": "s1", "message": "触发工具失败" }
```

可选请求头：`X-Trace-Id`。

**成功 / 降级响应（均 HTTP 200）**

```json
{ "sessionId": "s1", "traceId": "…", "answer": "…" }
```

**校验失败**：`sessionId` / `message` 空白 → HTTP **400**，`answer` 为错误说明。

### 3.4 配置（示例）

```yaml
server:
  port: 8087

observability:
  log:
    max-preview-chars: 32
  tools:
    force-fail: false          # true 时工具故意失败，便于演练
  circuit-breaker:
    window-size: 20
    failure-rate-threshold: 0.5
    open-millis: 30000
  timeout:
    # 与 spring.ai / http 客户端超时对齐（实现时落到具体属性）
```

### 3.5 日志脱敏规则

- 打印：`traceId`、`sessionId`、耗时、结果类型（ok / degraded / bad_request）
- `message` / `answer`：仅前 `max-preview-chars` + `…`（或长度）
- 禁止：API Key、完整长文本、未捕获异常的整段 stack 回给客户端

### 3.6 降级话术（示例，实现可微调）

| 场景 | 用户可见 answer |
|------|-----------------|
| 工具失败 | 说明暂时无法完成该工具操作，请稍后重试（附 traceId 提示可反馈） |
| 模型超时 | 模型响应超时，请稍后重试 |
| 熔断开路 | 服务暂时繁忙（保护中），请稍后重试 |

真实异常只进服务端日志（含 traceId）。

### 3.7 故障演练清单（文档产出）

`doc/notes/w07-observability-drill.md` 至少覆盖：

1. 工具失败（`force-fail=true`）  
2. 模型超时（可模拟或文档说明如何压超时）  
3. 模型 5xx / 不可达  
4. 熔断触发与恢复  
5. 日志中如何用 traceId 串联  

## 4. 测试

- `ChatControllerTest`：空白参数 400；强制失败路径返回降级文案且 body 无 stack trace；响应含 `traceId`
- `ChatMetricsTest` / Filter 测：调用后计数变化；无 header 时生成 traceId
- `SimpleCircuitBreakerTest`：失败率达标后开路

## 5. 文档与记忆

| 文件 | 内容 |
|------|------|
| `modules/07-observability/README.md` | 端口、演练开关、metrics、curl |
| `doc/notes/w07-observability-drill.md` | 演练清单 + 脱敏/熔断说明 |
| `PROJECT_MEMORY.md` + `project-memory.mdc` | Week1–7 ✅ → 下一步 Week8 RAG |

## 6. 验收清单

- [ ] 服务可启动，`POST :8087/api/chat` 可用  
- [ ] 工具强制失败 → 可读降级，客户端无堆栈  
- [ ] 日志含 traceId/sessionId，message 已截断  
- [ ] `GET /api/metrics` 可见基础计数  
- [ ] 演练清单文档存在  

## 7. 范围外

- Micrometer/Prometheus 完整接入  
- Resilience4j 正式熔断库  
- RAG / 摘要长记忆  
- 修改 `06-session-memory` 源码  
- Spring AI 2.0 / Boot 4  

---

*对应确认：新模块 A + 轻量工程方案 1（教学版熔断，降级 HTTP 200）。*
