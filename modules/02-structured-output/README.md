# 02-structured-output（Week 2）

把 Prompt 当成可测试契约：工单文本 → 结构化 JSON，带 schema 校验与失败重试，并对比不同 temperature 的成功率。

依赖：`01-hello-llm`（复用 OpenAI 兼容客户端与 `config/llm-settings.json`）

## 能力

- `TicketPromptTemplate`：角色约束 + few-shot + 严格 JSON 要求（明确不用思维链）
- `JsonExtractor`：从纯 JSON / Markdown fence 中抽取对象
- `TicketClassificationValidator`：校验 category / priority / summary / confidence
- `StructuredTicketClassifier`：调用 LLM → 抽取 → 校验 → 失败反馈重试
- `TemperatureEvalApp`：20 条样本，对比 `temperature=0.0` 与 `0.7`

## JSON 契约

```json
{
  "category": "BUG",
  "priority": "P1",
  "summary": "登录按钮无响应",
  "confidence": 0.86
}
```

- category：`BILLING | BUG | FEATURE | ACCOUNT | OTHER`
- priority：`P0 | P1 | P2 | P3`
- confidence：`[0, 1]`

## 运行

```bash
# 单测（不调用模型）
mvn -s .mvn/local-settings.xml -pl modules/02-structured-output -am test

# 温度对比评测（会调用模型，产生费用）
mvn -s .mvn/local-settings.xml -pl modules/02-structured-output -am install -DskipTests
mvn -s .mvn/local-settings.xml -pl modules/02-structured-output exec:java
```

确保仓库根目录存在 `config/llm-settings.json`。

## 本周验收口述题

1. 为什么把输出校验当成接口契约，而不是「再写一句请输出 JSON」就结束？
2. 失败重试时，把校验错误回灌给模型，解决的是什么问题？
3. 温度升高后，你更可能看到 schema 失败还是标签漂移？为什么？
