package com.zfjbkc.structured.validate;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.zfjbkc.structured.model.TicketCategories;
import com.zfjbkc.structured.model.TicketClassification;
import com.zfjbkc.structured.model.TicketPriorities;

/**
 * 工单分类 JSON 的本地 schema 校验器。
 *
 * <p>把「模型输出」当成不可信输入：先校验结构与枚举，再交给业务使用，
 * 避免把半残 JSON 或越界字段直接当结果。
 */
public final class TicketClassificationValidator {

    /**
     * 校验 JSON 字符串是否满足分类契约。
     *
     * @param json 已抽取的 JSON 对象文本
     * @return 成功时带 {@link TicketClassification}；失败时带错误说明
     */
    public ValidationResult validate(String json) {
        JSONObject root;
        try {
            root = JSON.parseObject(json);
        } catch (Exception e) {
            return ValidationResult.fail("invalid JSON: " + e.getMessage());
        }
        if (root == null) {
            return ValidationResult.fail("invalid JSON: empty object");
        }

        String category = root.getString("category");
        if (category == null || category.isBlank()) {
            return ValidationResult.fail("missing field: category");
        }
        // 统一大写，兼容模型偶尔输出小写枚举
        category = category.trim().toUpperCase();
        if (!TicketCategories.ALL.contains(category)) {
            return ValidationResult.fail("invalid category: " + category + ", allowed=" + TicketCategories.ALL);
        }

        String priority = root.getString("priority");
        if (priority == null || priority.isBlank()) {
            return ValidationResult.fail("missing field: priority");
        }
        priority = priority.trim().toUpperCase();
        if (!TicketPriorities.ALL.contains(priority)) {
            return ValidationResult.fail("invalid priority: " + priority + ", allowed=" + TicketPriorities.ALL);
        }

        String summary = root.getString("summary");
        if (summary == null || summary.isBlank()) {
            return ValidationResult.fail("missing or blank field: summary");
        }

        if (!root.containsKey("confidence") || root.get("confidence") == null) {
            return ValidationResult.fail("missing field: confidence");
        }
        double confidence;
        try {
            confidence = root.getDoubleValue("confidence");
        } catch (Exception e) {
            return ValidationResult.fail("invalid confidence: not a number");
        }
        if (confidence < 0.0 || confidence > 1.0) {
            return ValidationResult.fail("confidence out of range [0,1]: " + confidence);
        }

        return ValidationResult.ok(new TicketClassification(category, priority, summary.trim(), confidence));
    }
}
