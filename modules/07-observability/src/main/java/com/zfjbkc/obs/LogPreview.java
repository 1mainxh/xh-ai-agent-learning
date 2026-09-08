package com.zfjbkc.obs;

/**
 * 日志预览截断工具，用于脱敏日志中只输出文本前若干字符。
 */
public final class LogPreview {

    private LogPreview() {
    }

    /**
     * 截取文本前 {@code maxChars} 个字符；超长时在末尾追加省略号「…」。
     *
     * @param text     原始文本，可为 null
     * @param maxChars 最大保留字符数（不含省略号）
     * @return 预览文本；输入为 null 时返回 null
     */
    public static String preview(String text, int maxChars) {
        if (text == null) {
            return null;
        }
        if (text.length() <= maxChars) {
            return text;
        }
        return text.substring(0, maxChars) + "…";
    }
}
