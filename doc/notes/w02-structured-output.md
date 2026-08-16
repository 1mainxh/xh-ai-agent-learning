# Week 2 笔记：Prompt 工程与结构化输出

> 目标：把 Prompt 当作可测试的接口契约。

## 本周代码

- 模块：`modules/02-structured-output`
- 样本：`src/main/resources/samples/tickets.json`（20 条输入输出对）
- 评测：`TemperatureEvalApp`

## 关键概念

| 概念 | 要点 |
|------|------|
| 角色设定 | system 里写清「只输出 JSON、字段枚举、禁止解释」 |
| Few-shot | 给 1–2 个输入输出对，稳定格式与口径 |
| 思维链 | 结构化抽取任务通常关闭；过程文本会破坏 JSON 契约 |
| 输出校验 | 枚举、必填、区间；失败要有可读错误 |
| 失败重试 | 把校验错误回灌，让模型按契约修正 |

## 契约字段

- `category`：BILLING / BUG / FEATURE / ACCOUNT / OTHER
- `priority`：P0 / P1 / P2 / P3
- `summary`：一句话中文
- `confidence`：0~1

## 评测指标

对同一批 20 条样本：

1. **schemaSuccess**：能抽出并通过校验的比例  
2. **labelSuccess**：category 与期望标签一致的比例  

建议对比 `temperature=0.0` 与 `0.7`，把 SUMMARY 行抄到这里：

```text
temperature=0.0 schemaSuccess=20/20 (100.0%) labelSuccess=19/20 (95.0%)
temperature=0.7 schemaSuccess=20/20 (100.0%) labelSuccess=20/20 (100.0%)
```

（以上为 2026-08-16 对本仓库样本的一次实测；可复跑更新。）

## 口述验收

1. 幻觉与「格式失败」不是一回事：后者可用 schema + 重试显著降低。  
2. `max_tokens` 不够时可能截断 JSON，表现为抽取失败。  
3. 温度升高通常增加多样性，结构化任务更容易格式漂移或标签不稳。

## 命令

```bash
mvn -s .mvn/local-settings.xml -pl modules/02-structured-output -am test
mvn -s .mvn/local-settings.xml -pl modules/02-structured-output -am install -DskipTests
mvn -s .mvn/local-settings.xml -pl modules/02-structured-output exec:java
```
