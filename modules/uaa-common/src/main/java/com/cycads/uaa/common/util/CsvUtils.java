package com.cycads.uaa.common.util;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * 逗号分隔字符串与集合的互转。
 */
public final class CsvUtils {

    private CsvUtils() {
    }

    public static List<String> split(String value) {
        List<String> result = new ArrayList<>();
        if (value == null || value.isBlank()) {
            return result;
        }
        for (String item : value.split(",")) {
            String trimmed = item.trim();
            if (!trimmed.isEmpty()) {
                result.add(trimmed);
            }
        }
        return result;
    }

    public static String join(Collection<String> values) {
        if (values == null || values.isEmpty()) {
            return "";
        }
        return String.join(",", values);
    }
}
