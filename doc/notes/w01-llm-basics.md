# Week 1 术语表：LLM 应用基础

> 目标：能用工程语言讲清「请求 → 模型 → 响应」全链路。

## 核心链路

1. **构造 messages**：system / user /（可选历史）assistant  
2. **HTTP POST** `/chat/completions`（OpenAI 兼容）  
3. **模型采样生成**：受 temperature、top-p、max_tokens 约束  
4. **返回**：
   - 同步：完整 `message.content` + `usage`
   - 流式：SSE `data:` 增量 `delta.content`，最后 `[DONE]`

本周代码：`modules/01-hello-llm`  
配置文件：`config/llm-settings.json`（示例见 `config/llm-settings.example.json`）  
JSON 库：Fastjson2

## 术语

| 术语 | 含义 | 工程上怎么用 |
|------|------|--------------|
| Token | 模型计费/截断的基本单位（不一定等于字或词） | 看 `usage`；控制成本与上下文 |
| Context Window | 单次请求可容纳的最大 token（输入+输出相关） | 超长对话要截断/摘要 |
| Temperature | 采样随机性；越高越发散 | 分类/抽取偏低（0~0.3）；创意可偏高 |
| Top-p | 核采样，累计概率阈值 | 与 temperature 同类旋钮，别同时猛调 |
| System | 系统角色，放规则与身份 | 稳定约束写这里 |
| User | 用户输入 | 业务问题、原始文本 |
| Assistant | 模型回复 | 多轮时作为历史消息回灌 |
| max_tokens | 限制**本次生成**长度上限 | 防爆量；不解决「答错」 |
| finish_reason | 结束原因：`stop` / `length` 等 | `length` 表示被截断，要警惕答案不完整 |
| 幻觉 (Hallucination) | 看起来合理但事实错误的输出 | 用检索/工具/校验约束，不只靠 Prompt |
| 结构化输出 | 要求 JSON 等固定格式 | Week 2 重点；需校验与重试 |

## 口述验收（建议自己答一遍）

### 1) 为什么会幻觉？

模型本质是按训练分布做下一 token 预测，不是查数据库。  
当信息不足、问题含糊、或被要求「必须给出确定答案」时，它仍可能生成流畅但错误的内容。

### 2) 为什么要限制 max_tokens？

- 控制成本与延迟  
- 避免一次生成过长拖垮下游  
- **不能**保证正确性；若 `finish_reason=length`，说明可能被截断，需要提高限额或改 Prompt 要求更短

### 3) 同步 vs 流式

- 同步：等完整 JSON，适合批处理/后台任务  
- 流式：SSE 边生成边推，适合聊天 UI 降低首字延迟  

## 本周命令

```bash
mvn -s .mvn/local-settings.xml -pl modules/01-hello-llm -am test
mvn -s .mvn/local-settings.xml -pl modules/01-hello-llm -am package -DskipTests
mvn -s .mvn/local-settings.xml -pl modules/01-hello-llm exec:java
```
