package com.zfjbkc.ragq.retrieval;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KeywordIndexTest {

    @Test
    void rebuildAndSearchByKeyword() {
        KeywordIndex index = new KeywordIndex();
        index.rebuild(List.of(
                chunk("a#0", "notes/a.md", "SimpleVectorStore 用于本地向量检索"),
                chunk("b#0", "notes/b.md", "会话记忆 MessageWindowChatMemory")
        ));

        List<Map.Entry<String, Double>> hits = index.search("SimpleVectorStore 向量", 5);
        assertFalse(hits.isEmpty());
        assertEquals("a#0", hits.get(0).getKey());
        assertTrue(index.overlapRatio("SimpleVectorStore", "a#0") > 0);
    }

    private static KeywordIndex.IndexedChunk chunk(String id, String source, String text) {
        Set<String> tokens = new HashSet<>(SimpleTokenizer.tokenize(text));
        return new KeywordIndex.IndexedChunk(id, text, source, Map.of("source", source), tokens);
    }
}
