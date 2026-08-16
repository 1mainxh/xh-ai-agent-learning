package com.zfjbkc.structured.validate;

import com.zfjbkc.structured.model.TicketClassification;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TicketClassificationValidatorTest {

    private final TicketClassificationValidator validator = new TicketClassificationValidator();

    @Test
    void validate_acceptsValidPayload() {
        ValidationResult result = validator.validate("""
                {
                  "category": "BUG",
                  "priority": "P1",
                  "summary": "支付按钮点击无响应",
                  "confidence": 0.91
                }
                """);
        assertTrue(result.valid());
        TicketClassification c = result.value();
        assertEquals("BUG", c.category());
        assertEquals("P1", c.priority());
        assertEquals(0.91, c.confidence(), 1e-6);
    }

    @Test
    void validate_rejectsUnknownCategory() {
        ValidationResult result = validator.validate("""
                {
                  "category": "UNKNOWN",
                  "priority": "P1",
                  "summary": "xxx",
                  "confidence": 0.5
                }
                """);
        assertFalse(result.valid());
        assertTrue(result.errorMessage().contains("category"));
    }

    @Test
    void validate_rejectsOutOfRangeConfidence() {
        ValidationResult result = validator.validate("""
                {
                  "category": "FEATURE",
                  "priority": "P3",
                  "summary": "希望支持导出",
                  "confidence": 1.5
                }
                """);
        assertFalse(result.valid());
        assertTrue(result.errorMessage().contains("confidence"));
    }
}
