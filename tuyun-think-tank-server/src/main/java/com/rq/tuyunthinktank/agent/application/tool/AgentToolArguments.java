package com.rq.tuyunthinktank.agent.application.tool;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** 工具参数的安全读取器，避免模型返回非预期类型时直接抛 ClassCastException。 */
public final class AgentToolArguments {
    private AgentToolArguments() {
    }

    public static String text(Map<String, Object> args, String key) {
        Object value = args == null ? null : args.get(key);
        return value == null ? null : String.valueOf(value).trim();
    }

    public static String text(Map<String, Object> args, String key, String defaultValue) {
        String value = text(args, key);
        return value == null || value.isEmpty() ? defaultValue : value;
    }

    public static Long longValue(Map<String, Object> args, String key) {
        Object value = args == null ? null : args.get(key);
        if (value == null) return null;
        if (value instanceof Number) return ((Number) value).longValue();
        String text = String.valueOf(value).trim();
        if (text.isEmpty()) return null;
        try {
            return Long.valueOf(text);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static int intValue(Map<String, Object> args, String key, int defaultValue, int min, int max) {
        Long value = longValue(args, key);
        int result = value == null ? defaultValue : value.intValue();
        return Math.max(min, Math.min(max, result));
    }

    public static boolean bool(Map<String, Object> args, String key) {
        Object value = args == null ? null : args.get(key);
        if (value instanceof Boolean) return (Boolean) value;
        return value != null && "true".equalsIgnoreCase(String.valueOf(value));
    }

    public static List<String> strings(Map<String, Object> args, String key) {
        Object value = args == null ? null : args.get(key);
        if (!(value instanceof List<?>)) return Collections.emptyList();
        List<String> result = new ArrayList<>();
        for (Object item : (List<?>) value) {
            if (item != null && !String.valueOf(item).trim().isEmpty()) {
                result.add(String.valueOf(item).trim());
            }
        }
        return result;
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> object(Map<String, Object> args, String key) {
        Object value = args == null ? null : args.get(key);
        return value instanceof Map<?, ?> ? (Map<String, Object>) value : Collections.emptyMap();
    }
}