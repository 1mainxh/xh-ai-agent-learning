package com.zfjbkc.agent.json;

/**
 * 从模型原始文本中抽取 JSON 对象。
 *
 * <p>Agent 决策要求结构化输出，但仍需容错 Markdown fence 与前后说明文字。
 */
public final class JsonExtractor {

    private JsonExtractor() {
    }

    /**
     * 抽取首个完整 JSON 对象文本（从第一个 '{' 到最后一个 '}'）。
     *
     * @param raw 模型原始输出
     * @return JSON 对象字符串
     * @throws IllegalArgumentException 找不到对象结构时
     */
    public static String extractObject(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Missing JSON object in model output");
        }
        String text = raw.trim();
        int fenceStart = text.indexOf("```");
        if (fenceStart >= 0) {
            int contentStart = text.indexOf('\n', fenceStart);
            int fenceEnd = text.indexOf("```", fenceStart + 3);
            if (contentStart > 0 && fenceEnd > contentStart) {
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
