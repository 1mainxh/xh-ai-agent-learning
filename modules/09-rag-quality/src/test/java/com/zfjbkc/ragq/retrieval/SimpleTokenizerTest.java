package com.zfjbkc.ragq.retrieval;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class SimpleTokenizerTest {

    @Test
    void tokenizesEnglishAndChinese() {
        var tokens = SimpleTokenizer.tokenize("SimpleVectorStore 本地向量");
        assertTrue(tokens.contains("simplevectorstore") || tokens.stream().anyMatch(t -> t.contains("simple")));
        assertTrue(tokens.stream().anyMatch(t -> t.contains("本地") || t.contains("向量")));
    }
}
