package com.aicte.smartverify.anomaly.service;

import java.util.HashSet;
import java.util.Map;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

final class GeminiValidator {
    private static final JsonMapper JSON = JsonMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_READING_DUP_TREE_KEY,
                    DeserializationFeature.FAIL_ON_TRAILING_TOKENS).build();

    static String validate(String response, Map<String, GeminiInput> fields) {
        require(response != null && !response.isBlank() && response.length() <= 262144);
        var candidates = JSON.readTree(response.strip().replaceFirst("^\\uFEFF", "")).path("candidates");
        require(candidates.isArray() && candidates.size() == 1);
        var candidate = candidates.get(0);
        require("STOP".equals(candidate.path("finishReason").asString("")));
        var parts = candidate.path("content").path("parts");
        require(parts.isArray() && !parts.isEmpty());
        var body = new StringBuilder();
        for (var part : parts) {
            require(part.path("text").isString() && !part.path("thought").asBoolean(false));
            body.append(part.get("text").asString());
        }
        String payload = body.toString().strip().replaceFirst("^\\uFEFF", "").strip();
        if (payload.startsWith("```json") && payload.endsWith("```"))
            payload = payload.substring(7, payload.length() - 3).strip();
        require(payload.startsWith("{") && payload.endsWith("}"));
        var root = JSON.readTree(payload);
        require(root.isObject() && root.size() == 2 && root.path("version").isString()
                && GeminiPrompt.VERSION.equals(root.get("version").asString()));
        var findings = root.path("findings");
        require(findings.isArray() && findings.size() <= 3);

        // Exact tree equality enforces keys, types and enums independently of order.
        var required = new HashSet<tools.jackson.databind.JsonNode>();
        fields.forEach((field, value) -> {
            String reason;
            String severity;
            if (!value.readable()) {
                reason = "UNREADABLE";
                severity = "LOW";
            } else if (value.observed() == null) {
                reason = "MISSING";
                severity = "MEDIUM";
            } else if (!value.expected().equals(value.observed())) {
                reason = "MISMATCH";
                severity = field.equals("registration_id") ? "HIGH" : "MEDIUM";
            } else {
                return;
            }
            required.add(JSON.createObjectNode().put("field", field)
                    .put("reason", reason).put("severity", severity));
        });
        for (var finding : findings) require(required.remove(finding));
        require(required.isEmpty());
        return JSON.writeValueAsString(root);
    }

    private static void require(boolean valid) {
        if (!valid) throw new IllegalArgumentException();
    }
}
