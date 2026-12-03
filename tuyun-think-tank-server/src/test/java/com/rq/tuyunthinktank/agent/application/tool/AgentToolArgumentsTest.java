package com.rq.tuyunthinktank.agent.application.tool;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AgentToolArgumentsTest {

    @Test
    void readsStringsAndBounds() {
        Map<String, Object> args = Map.of(
                "query", "海边",
                "limit", 200,
                "tags", List.of("海岸", "蓝色"),
                "confirmed", true
        );
        assertEquals("海边", AgentToolArguments.text(args, "query"));
        assertEquals(30, AgentToolArguments.intValue(args, "limit", 12, 1, 30));
        assertEquals(List.of("海岸", "蓝色"), AgentToolArguments.strings(args, "tags"));
        assertTrue(AgentToolArguments.bool(args, "confirmed"));
        assertFalse(AgentToolArguments.bool(args, "missing"));
    }

    @Test
    void buildsObjectSchema() {
        Map<String, Object> schema = AgentSchema.schema(Map.of(
                "query", AgentSchema.property("string", "查询")
        ), "query");
        assertEquals("object", schema.get("type"));
        assertEquals(List.of("query"), schema.get("required"));
    }
}