package com.zfjbkc.structured.eval;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.zfjbkc.structured.model.TicketClassification;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * 工单评测样本加载与标签比对工具。
 *
 * <p>样本放在 classpath，保证 {@code exec:java} 与单测使用同一套输入输出对。
 */
public final class TicketSamples {

    /**
     * 单条评测样本。
     *
     * @param id               样本编号，便于日志定位
     * @param text             工单原文
     * @param expectedCategory 期望 category（用于 labelSuccess）
     */
    public record Sample(String id, String text, String expectedCategory) {
    }

    private TicketSamples() {
    }

    /**
     * 从 classpath 加载 {@code /samples/tickets.json}。
     *
     * @return 样本列表（当前约定 20 条）
     * @throws IllegalStateException 资源缺失或读取失败时
     */
    public static List<Sample> loadClasspath() {
        try (InputStream in = TicketSamples.class.getResourceAsStream("/samples/tickets.json")) {
            if (in == null) {
                throw new IllegalStateException("Classpath resource /samples/tickets.json not found");
            }
            String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            JSONArray array = JSON.parseArray(text);
            List<Sample> samples = new ArrayList<>();
            for (int i = 0; i < array.size(); i++) {
                JSONObject item = array.getJSONObject(i);
                samples.add(new Sample(
                        item.getString("id"),
                        item.getString("text"),
                        item.getString("expectedCategory")
                ));
            }
            return samples;
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load ticket samples", e);
        }
    }

    /**
     * 判断模型 category 是否与期望标签一致（忽略大小写）。
     *
     * <p>与 schemaSuccess 分离：先保证「能解析」，再衡量「分得对」。
     */
    public static boolean categoryMatch(TicketClassification actual, String expectedCategory) {
        return actual != null
                && expectedCategory != null
                && expectedCategory.equalsIgnoreCase(actual.category());
    }
}
