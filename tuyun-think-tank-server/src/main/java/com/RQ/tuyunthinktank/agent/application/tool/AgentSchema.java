package com.RQ.tuyunthinktank.agent.application.tool;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 统一的 OpenAI-compatible JSON Schema 构造工具。 */
public final class AgentSchema {
    private AgentSchema() {
    }

    public static Map<String, Object> property(String type, String description) {
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("type", type);
        value.put("description", description);
        return value;
    }

    public static Map<String, Object> enumProperty(String type, String description, String... values) {
        Map<String, Object> value = property(type, description);
        List<String> options = new ArrayList<>();
        for (String item : values) options.add(item);
        value.put("enum", options);
        return value;
    }

    public static Map<String, Object> array(String description) {
        Map<String, Object> value = property("array", description);
        value.put("items", Map.of("type", "string"));
        return value;
    }

    public static Map<String, Object> schema(Map<String, Object> properties, String... required) {
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("type", "object");
        value.put("properties", properties);
        value.put("required", List.of(required));
        value.put("additionalProperties", false);
        return value;
    }
}