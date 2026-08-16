package com.zfjbkc.structured.json;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JsonExtractorTest {

    @Test
    void extract_parsesPlainJsonObject() {
        String raw = """
                {"category":"BUG","priority":"P1","summary":"登录失败","confidence":0.9}
                """;
        String json = JsonExtractor.extractObject(raw);
        assertTrue(json.contains("\"category\":\"BUG\""));
    }

    @Test
    void extract_parsesFencedJsonBlock() {
        String raw = """
                这是分类结果：
                ```json
                {"category":"BILLING","priority":"P2","summary":"发票问题","confidence":0.8}
                ```
                """;
        String json = JsonExtractor.extractObject(raw);
        assertTrue(json.contains("\"category\":\"BILLING\""));
    }

    @Test
    void extract_throwsWhenNoJsonObject() {
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> JsonExtractor.extractObject("没有 JSON")
        );
        assertEquals(true, ex.getMessage().contains("JSON object"));
    }
}
