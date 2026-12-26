package com.aicte.smartverify.anomaly.service;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public record GeminiInput(String expected, String observed, boolean readable) {
    @Override
    public String toString() {
        return "GeminiInput[redacted]";
    }

    static final List<String> FIELDS = List.of("institution_name", "registration_id", "valid_until");

    static Map<String, GeminiInput> filter(Map<String, GeminiInput> source) {
        var safe = new TreeMap<String, GeminiInput>();
        for (String field : FIELDS) {
            GeminiInput value = source == null ? null : source.get(field);
            if (value == null || value.expected == null || value.expected.isBlank()) {
                throw new IllegalArgumentException();
            }
            String observed = value.readable && value.observed != null && !value.observed.isBlank()
                    ? value.observed : null;
            check(value.expected);
            if (observed != null) check(observed);
            safe.put(field, new GeminiInput(value.expected, observed, value.readable));
        }
        return Map.copyOf(safe);
    }

    private static void check(String text) {
        if (text.length() > 256 || text.contains("@") || text.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException();
        }
    }
}
