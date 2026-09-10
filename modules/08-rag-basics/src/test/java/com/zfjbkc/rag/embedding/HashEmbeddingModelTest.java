package com.zfjbkc.rag.embedding;

import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HashEmbeddingModelTest {

    @Test
    void sameTextSameVector() {
        HashEmbeddingModel model = new HashEmbeddingModel(16);
        float[] a = model.embed(new Document("Week 8 RAG"));
        float[] b = model.embedText("Week 8 RAG");
        assertArrayEquals(a, b, 1e-6f);
        assertEquals(16, a.length);
    }

    @Test
    void differentTextDifferentVector() {
        HashEmbeddingModel model = new HashEmbeddingModel(16);
        float[] a = model.embedText("alpha");
        float[] b = model.embedText("beta");
        boolean same = true;
        for (int i = 0; i < a.length; i++) {
            if (Math.abs(a[i] - b[i]) > 1e-6f) {
                same = false;
                break;
            }
        }
        assertTrue(!same);
    }

    @Test
    void callBatch() {
        HashEmbeddingModel model = new HashEmbeddingModel(8);
        EmbeddingResponse response = model.call(new EmbeddingRequest(List.of("a", "b"), null));
        assertEquals(2, response.getResults().size());
        assertEquals(8, model.dimensions());
    }

    @Test
    void rejectsNonPositiveDims() {
        assertThrows(IllegalArgumentException.class, () -> new HashEmbeddingModel(0));
    }
}
