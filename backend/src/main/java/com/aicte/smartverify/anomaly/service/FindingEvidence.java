package com.aicte.smartverify.anomaly.service;

import java.util.Map;
import tools.jackson.databind.json.JsonMapper;

final class FindingEvidence {
    private static final JsonMapper JSON = JsonMapper.builder().build();

    static String build(String field, long left, long right, String a, String b) {
        return JSON.writeValueAsString(Map.of("field", field,
                "leftVersionId", left, "rightVersionId", right,
                "left", mask(a), "right", mask(b)));
    }

    private static String mask(String value) {
        if (value == null || value.isBlank()) return "[absent]";
        return value.length() < 6 ? "***" : "***" + value.substring(value.length() - 2);
    }
}
