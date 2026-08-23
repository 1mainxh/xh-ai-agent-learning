# Week 3 笔记：Agent 范式入门

> 目标：分清 Chatbot / RAG / Agent / Workflow；亲手跑通「决策 → 工具 → 观察」循环。

## 本周代码

- 模块：`modules/03-mini-agent-loop`
- 入口：`MiniAgentApp`
- 核心：`MiniAgentLoop` + `ActionParser` + `ToolRegistry`

## 架构对比表

| 维度 | Chatbot | Workflow | Agent |
|------|---------|----------|-------|
| 控制流 | 单轮/多轮问答，路径固定在对话里 | 开发者预先编排步骤 | 模型动态选下一步（工具或结束） |
| 外部动作 | 通常无（或隐藏在后端） | 每步确定性调用 | 按需 tool_call |
| 可控性 | 高（只聊天） | 最高（路径已知） | 中低（需护栏：步数/白名单/校验） |
| 成本与延迟 | 低 | 可预测 | 可能多轮模型调用，波动大 |
| 典型场景 | FAQ、润色、摘要 | 审批流、ETL、固定客服话术树 | 探索式任务：查资料→计算→汇总 |

## 哪些业务不该上 Agent（口述示例）

1. **强合规 / 资金动账**：路径必须审计固定，用 Workflow + 人工确认，而不是让模型自由选写工具。  
2. **步骤已知且稳定**：例如「校验 → 落库 → 发短信」，Workflow 更便宜可控。  
3. **只需一次回答**：文案改写、翻译，Chatbot 足够。  
4. **工具副作用大且难回滚**：未做权限分级前，不要给 Agent 开放删除/转账类工具。

## 本周关键设计

- 动作只有 `tool_call` / `final`，延续 Week2 契约思维  
- 未知工具 → 失败观察，而不是抛崩  
- `read_doc` 限制在 `doc/`，示范工具安全边界  

## 命令

```bash
mvn -s .mvn/local-settings.xml -pl modules/03-mini-agent-loop -am test
mvn -s .mvn/local-settings.xml -pl modules/03-mini-agent-loop -am install -DskipTests
mvn -s .mvn/local-settings.xml -pl modules/03-mini-agent-loop exec:java
```
