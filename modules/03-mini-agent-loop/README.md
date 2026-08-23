# 03-mini-agent-loop（Week 3）

手写伪 Agent 循环（无 Spring AI / LangChain4j）：

```text
目标 → 模型输出动作 JSON → 本地工具 → 观察回灌 → 再决策 … → final
```

依赖：`01-hello-llm` + `config/llm-settings.json`

## 动作契约

```json
{"type":"tool_call","tool":"calc","args":{"op":"add","a":1,"b":2}}
{"type":"final","answer":"..."}
```

## 内置工具

| 名称 | 作用 |
|------|------|
| `now` | 当前时间（可选 timezone） |
| `calc` | 四则运算 add/sub/mul/div |
| `read_doc` | 只读 `doc/` 下相对路径文本（防目录穿越） |

## 护栏

- `maxSteps`：防止无限循环
- 工具白名单：未知工具变成观察，不崩进程
- 动作 JSON 解析失败：同一步内短重试并回灌错误

## 运行

```bash
mvn -s .mvn/local-settings.xml -pl modules/03-mini-agent-loop -am test
mvn -s .mvn/local-settings.xml -pl modules/03-mini-agent-loop -am install -DskipTests
mvn -s .mvn/local-settings.xml -pl modules/03-mini-agent-loop exec:java
# 自定义目标：
mvn -s .mvn/local-settings.xml -pl modules/03-mini-agent-loop exec:java -Dexec.args='先算 10/2，再告诉我结果'
```

## 本周验收口述

1. Chatbot / Agent / Workflow 区别？
2. 哪些业务不该上 Agent？
3. 为什么动作必须是 JSON 契约而不是自然语言「请调用某某工具」？
