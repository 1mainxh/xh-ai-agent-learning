package com.zfjbkc.ragq.retrieval;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 教学用简易分词：英文词 + 汉字 1～2 字片。
 */
public final class SimpleTokenizer {

    private static final Pattern TOKEN = Pattern.compile("[a-z0-9_]+|[\\u4e00-\\u9fff]{1,2}");

    private SimpleTokenizer() {
    }

    /**
     * @param text 原文
     * @return 小写 token 列表（去重保序）
     */
    public static List<String> tokenize(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        Matcher matcher = TOKEN.matcher(text.toLowerCase(Locale.ROOT));
        Set<String> ordered = new LinkedHashSet<>();
        while (matcher.find()) {
            ordered.add(matcher.group());
        }
        return new ArrayList<>(ordered);
    }
}
