package com.zfjbkc.agent.action;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ActionParserTest {

    private final ActionParser parser = new ActionParser();

    @Test
    void parse_toolCallFromPlainJson() {
        AgentAction action = parser.parse("""
                {"type":"tool_call","tool":"now","args":{}}
                """);
        assertEquals(ActionType.TOOL_CALL, action.type());
        assertEquals("now", action.tool());
        assertTrue(action.args().isEmpty());
    }

    @Test
    void parse_finalFromFencedJson() {
        AgentAction action = parser.parse("""
                ```json
                {"type":"final","answer":"现在是演示时间"}
                ```
                """);
        assertEquals(ActionType.FINAL, action.type());
        assertEquals("现在是演示时间", action.answer());
    }

    @Test
    void parse_rejectsUnknownType() {
        assertThrows(IllegalArgumentException.class, () -> parser.parse("""
                {"type":"think","content":"xxx"}
                """));
    }
}
