package com.zfjbkc.ragq.embedding;

import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.AbstractEmbeddingModel;
import org.springframework.ai.embedding.Embedding;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 确定性本地 Embedding（教学/单测）；分量非负，适配 SimpleVectorStore 的 score≥0 过滤。
 */
public final class HashEmbeddingModel extends AbstractEmbeddingModel {

    private final int dimensions;

    public HashEmbeddingModel(int dimensions) {
        if (dimensions <= 0) {
            throw new IllegalArgumentException("dimensions must be > 0");
        }
        this.dimensions = dimensions;
    }

    @Override
    public int dimensions() {
        return dimensions;
    }

    @Override
    public float[] embed(Document document) {
        return embedText(document == null ? "" : document.getText());
    }

    @Override
    public EmbeddingResponse call(EmbeddingRequest request) {
        List<String> inputs = request.getInstructions();
        List<Embedding> results = new ArrayList<>(inputs.size());
        for (int i = 0; i < inputs.size(); i++) {
            results.add(new Embedding(embedText(inputs.get(i)), i));
        }
        return new EmbeddingResponse(results);
    }

    public float[] embedText(String text) {
        String safe = text == null ? "" : text;
        float[] vector = new float[dimensions];
        byte[] bytes = safe.getBytes(StandardCharsets.UTF_8);
        for (int i = 0; i < dimensions; i++) {
            int hash = Objects.hash(safe, i);
            for (int b = 0; b < bytes.length; b++) {
                hash = 31 * hash + (bytes[b] & 0xff) + i;
            }
            vector[i] = (hash & 0xffff) / 65535.0f;
        }
        normalize(vector);
        return vector;
    }

    private static void normalize(float[] vector) {
        double sum = 0;
        for (float v : vector) {
            sum += (double) v * v;
        }
        if (sum == 0) {
            return;
        }
        float norm = (float) Math.sqrt(sum);
        for (int i = 0; i < vector.length; i++) {
            vector[i] /= norm;
        }
    }
}
