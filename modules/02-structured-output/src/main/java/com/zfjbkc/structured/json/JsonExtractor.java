package com.zfjbkc.structured.json;

/**
 * 从模型原始文本中抽取 JSON 对象字符串。
 *
 * <p>模型常在 JSON 外包一层解释或 Markdown 代码块；本工具尽量容错提取，
 * 真正的字段合法性仍交给后续 schema 校验。
 */
public final class JsonExtractor {

    private JsonExtractor() {
    }

    /**
     * 抽取首个完整 JSON 对象文本（从第一个 '{' 到最后一个 '}'）。
     *
     * <p>若存在 Markdown fence（三个反引号代码块），优先截取 fence 内内容。
     *
     * @param raw 模型原始输出，可为纯 JSON 或夹杂说明文字
     * @return 可被 Fastjson2 解析的 JSON 对象字符串
     * @throws IllegalArgumentException 找不到对象结构时
     */
    public static String extractObject(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Missing JSON object in model output");
        }
        String text = raw.trim();
        System.out.println("llm original result :" + text + "\n");
        int fenceStart = text.indexOf("```");
        if (fenceStart >= 0) {
            int contentStart = text.indexOf('\n', fenceStart);
            int fenceEnd = text.indexOf("```", fenceStart + 3);
            if (contentStart > 0 && fenceEnd > contentStart) {
                // 去掉 ```json 语言标记行，只保留 fence 主体
                text = text.substring(contentStart + 1, fenceEnd).trim();
                if (text.regionMatches(true, 0, "json", 0, 4)) {
                    text = text.substring(4).trim();
                }
            }
        }
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start < 0 || end <= start) {
            throw new IllegalArgumentException("Missing JSON object in model output");
        }
        return text.substring(start, end + 1);
    }
}
