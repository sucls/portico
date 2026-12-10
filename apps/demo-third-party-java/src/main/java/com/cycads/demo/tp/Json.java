package com.cycads.demo.tp;

import tools.jackson.databind.json.JsonMapper;

import java.util.Map;

/**
 * JSON 小工具（Jackson 3）。只做「读成 Map / 写回字符串」两件事，
 * 避免在各处重复构造 ObjectMapper。
 */
public final class Json {

    private static final JsonMapper MAPPER = JsonMapper.builder().build();

    private Json() {
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> parseObject(String json) {
        Object value = MAPPER.readValue(json, Object.class);
        if (!(value instanceof Map)) {
            throw new IllegalArgumentException("期望 JSON 对象，实际：" + json);
        }
        return (Map<String, Object>) value;
    }

    public static String pretty(Object value) {
        return MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(value);
    }

    public static String compact(Object value) {
        return MAPPER.writeValueAsString(value);
    }
}
