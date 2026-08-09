# 01-hello-llm（Week 1）

最小 OpenAI 兼容 Chat Completions Demo：

- 同步调用（拿到完整答案 + usage）
- SSE 流式调用（逐 token/片段打印）
- JSON 解析使用 Fastjson2

默认对接 DeepSeek（`https://api.deepseek.com`）。

## 配置

主配置文件（仓库根目录，含密钥，已 gitignore）：

`config/llm-settings.json`

首次使用：

```bash
cp config/llm-settings.example.json config/llm-settings.json
# 编辑 apiKey
```

示例内容：

```json
{
  "baseUrl": "https://api.deepseek.com",
  "model": "deepseek-chat",
  "apiKey": "sk-your-key"
}
```

可选覆盖（调试用）：环境变量 `LLM_API_KEY` / `LLM_BASE_URL` / `LLM_MODEL`，或系统属性 `llm.apiKey` / `llm.baseUrl` / `llm.model`。

## 运行

在仓库根目录：

```bash
# 单测
mvn -s .mvn/local-settings.xml -pl modules/01-hello-llm -am test

# 真正打模型（需有效 API Key；先 package 再 exec）
mvn -s .mvn/local-settings.xml -pl modules/01-hello-llm -am package -DskipTests
mvn -s .mvn/local-settings.xml -pl modules/01-hello-llm exec:java
```

> `.mvn/local-settings.xml` 使用阿里云中央仓镜像，避免本机全局 Nexus 私服不可达时拉依赖失败。

## 本周验收口述题

1. 一次请求里，system / user / assistant 各自扮演什么角色？
2. 为什么会幻觉？限制 `max_tokens` 解决的是什么问题、解决不了什么问题？
3. 同步与流式在 HTTP 协议层有何不同？
