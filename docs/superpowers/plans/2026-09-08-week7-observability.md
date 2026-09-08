# Week 7 Observability Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 新增 `modules/07-observability`：在 Chat + Memory + Tools 之上加入 traceId、日志脱敏、内存指标、工具失败降级、超时与教学版熔断，并产出故障演练清单。

**Architecture:** 独立 Boot 模块（端口 8087），结构对齐 W6 但不依赖改 W6 源码。`TraceIdFilter` 写入 MDC/响应头；`ChatController` 负责脱敏日志、熔断检查、捕获失败并返回 HTTP 200 降级文案；`ChatMetrics` + `GET /api/metrics`；`DemoTools` 支持 `observability.tools.force-fail`。

**Tech Stack:** Java 17、Spring Boot 3.4.5、Spring AI 1.0.1、JUnit 5、MockMvc。

## Global Constraints

- 规格：`docs/superpowers/specs/2026-09-08-week7-observability-design.md`
- 新模块；**不修改** `06-session-memory` 业务代码
- 端口 **8087**；响应含 `sessionId` + `traceId` + `answer`
- 降级：HTTP **200** + 可读 `answer`；异常细节只进日志
- 中文 Javadoc；`mvn -s .mvn/local-settings.xml ...`
- 不做：RAG、摘要长记忆、Micrometer 全栈、Resilience4j、Spring AI 2.0

## File Structure

| 路径 | 职责 |
|------|------|
| `pom.xml` | 注册 `modules/07-observability` |
| `modules/07-observability/pom.xml` | Boot + Spring AI（无需 JDBC memory） |
| `.../ObservabilityApplication.java` | 启动 + Listener |
| `.../LlmSettingsEnvironmentListener.java` | 配置桥接（目录名 `07-observability`） |
| `.../web/TraceIdFilter.java` | X-Trace-Id / MDC |
| `.../web/ChatController.java` | 聊天 + 脱敏 + 降级 |
| `.../web/MetricsController.java` | GET /api/metrics |
| `.../web/ChatRequest.java` / `ChatResponse.java` | DTO（Response 含 traceId） |
| `.../obs/ChatMetrics.java` | 计数器 |
| `.../obs/SimpleCircuitBreaker.java` | 教学熔断 |
| `.../obs/LogPreview.java` | 截断脱敏工具 |
| `.../tool/DemoTools.java` | 时间/读 doc + force-fail |
| `.../config/ObservabilityConfig.java` | Memory + Advisor + Tools + ChatClient |
| `application.yml` | 8087 + observability.* |
| 测试 + README + `doc/notes/w07-observability-drill.md` + 记忆回写 | |

---

### Task 1: 脚手架 + Trace/Metrics/熔断/脱敏（TDD，无 LLM）

**Files:**
- Modify: `pom.xml`
- Create: module `pom.xml`、`LogPreview`、`ChatMetrics`、`SimpleCircuitBreaker`、对应测试、`.gitignore` 无需改

**Interfaces:**
- `LogPreview.preview(String text, int maxChars)`
- `ChatMetrics.recordSuccess(long latencyMs)` / `recordFailure(...)` / `recordToolHit()` / snapshot getters
- `SimpleCircuitBreaker.allowRequest()` / `recordSuccess()` / `recordFailure()` / `isOpen()`

- [ ] **Step 1: 父 POM 注册模块**

```xml
<module>modules/07-observability</module>
```

- [ ] **Step 2: 模块 pom**（对齐 W4 精简版：web + spring-ai-starter-model-openai + test；**不要** jdbc memory starter）

- [ ] **Step 3: 写失败单测**

`LogPreviewTest`：null/短文本/超长截断带 `…`  
`ChatMetricsTest`：成功/失败/tool 计数  
`SimpleCircuitBreakerTest`：窗口内失败率达标后 `allowRequest()==false`；开路时间过后恢复（可用构造注入 clock 或短 openMillis）

- [ ] **Step 4: 实现三类工具类**（中文 Javadoc）

`SimpleCircuitBreaker` 建议构造：`(int windowSize, double failureRateThreshold, long openMillis)`；环形缓冲或队列记录最近结果。

- [ ] **Step 5: 测试通过并 Commit**

```bash
mvn -s .mvn/local-settings.xml -pl modules/07-observability -am test
git commit -m "$(cat <<'EOF'
Add Week 7 observability primitives: metrics, circuit breaker, log preview.

EOF
)"
```

---

### Task 2: Boot 装配 + Filter + Chat/Metrics API + 降级

**Files:**
- Create: Application、Listener、Config、DemoTools、Filter、Controllers、DTOs、yml
- Create: `ChatControllerTest`、`TraceIdFilterTest`（可选）

**Interfaces:**
- `POST /api/chat` → `ChatResponse(sessionId, traceId, answer)`
- `GET /api/metrics` → JSON 计数快照
- MDC key：`traceId`（Filter 设置）

- [ ] **Step 1: 写 `ChatControllerTest`（先失败）**

1. 空白 message/sessionId → 400，body 含 traceId（若 Filter 未加载可用 `@Import` 或仅 Controller 测时手动设；至少 answer 错误说明）  
2. `force-fail` 路径：mock ChatClient 抛异常 → 200 + 降级文案，body **不含** `Exception`/`at com.` 堆栈特征  
3. 成功路径：回写同一 sessionId；traceId 非空（可通过 MockMvc 设置请求头 `X-Trace-Id: t-1` 并期望响应 JSON/头一致）

- [ ] **Step 2: 实现 Listener / Application / yml（port 8087）**

```yaml
server.port: 8087
observability:
  log.max-preview-chars: 32
  tools.force-fail: false
  circuit-breaker:
    window-size: 20
    failure-rate-threshold: 0.5
    open-millis: 30000
```

- [ ] **Step 3: `TraceIdFilter`**

- Header `X-Trace-Id`；空则 UUID  
- `MDC.put("traceId", id)`；finally `MDC.remove`  
- `response.setHeader("X-Trace-Id", id)`  
- 请求 attribute 供 Controller 读取（如 `TRACE_ID_ATTR`）

- [ ] **Step 4: `DemoTools`**

对齐 W6 时间/读 doc；若 `observability.tools.force-fail=true`，在工具方法开头抛 `IllegalStateException("forced tool failure")` 或返回错误并由上层统一降级——**推荐抛异常**以便走 Controller catch。另可提供 `@Tool forceFailProbe` 仅在演练时由模型调用；配置开关更易测。

- [ ] **Step 5: `ObservabilityConfig`**

`MessageWindowChatMemory` max 20；`MessageChatMemoryAdvisor`；`ChatClient` defaultSystem + advisors + tools。超时：在 builder/`spring.ai.openai.*` 能设的 timeout 上设置合理值（如 60s）；实现时查 1.0.1 可用属性。

- [ ] **Step 6: `ChatController` 流程**

1. 解析 traceId（Filter attribute / MDC）  
2. 校验 sessionId/message → 400  
3. 若熔断开路 → 200 降级文案，metrics failure  
4. try：计时调用 ChatClient（CONVERSATION_ID=sessionId）；success metrics；脱敏日志  
5. catch：failure metrics + breaker.recordFailure；日志 error（含 traceId + 异常消息）；200 降级文案  

降级文案常量集中在小类 `DegradeMessages` 便于测试断言。

- [ ] **Step 7: `MetricsController`** 返回 calls/failures/toolHits/lastLatencyMs（及可选 breakerOpen）

- [ ] **Step 8: README + 全模块测试通过 + Commit**

```bash
git commit -m "$(cat <<'EOF'
Wire Week 7 observability chat API with degrade paths and metrics.

EOF
)"
```

---

### Task 3: 演练清单 + 项目记忆

**Files:**
- Create: `doc/notes/w07-observability-drill.md`
- Modify: `doc/memory/PROJECT_MEMORY.md`、`.cursor/rules/project-memory.mdc`

- [ ] **Step 1: 演练清单**覆盖工具失败、超时、模型 5xx、熔断、traceId 排查步骤与 curl

- [ ] **Step 2: 记忆回写** Week1–7 ✅；下一步 Week8 RAG；W7 一行模块说明

- [ ] **Step 3: Commit**

```bash
git commit -m "$(cat <<'EOF'
Document Week 7 observability drills and advance project memory to Week 8.

EOF
)"
```

---

## Spec coverage

| 规格项 | Task |
|--------|------|
| 新模块 07 + 8087 | 1–2 |
| traceId Filter | 2 |
| 日志脱敏 | 1（LogPreview）+ 2（Controller） |
| 指标 + /api/metrics | 1–2 |
| 工具失败降级 | 2 |
| 教学熔断 | 1–2 |
| 演练清单 + 记忆 | 3 |
| 不改 W6 | 全局 |

## 风险

- ChatClient mock 链需 stub `advisors(Consumer)`（对齐 W6 测试）。  
- force-fail 若仅抛工具内异常，需确认 Spring AI 是否包装后仍到 Controller；若被吞掉，改为 Controller 在调用前检查配置并直接降级（测更稳）。**优先**：配置为 true 时 Controller 在调用 ChatClient 前直接走降级并 `recordToolHit`+failure——保证验收可控；工具内也可同步抛错作双保险。
