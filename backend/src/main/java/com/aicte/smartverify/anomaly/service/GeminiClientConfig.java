package com.aicte.smartverify.anomaly.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
final class GeminiClientConfig {
    final String key;
    final String model;

    GeminiClientConfig(@Value("${GEMINI_API_KEY:}") String key,
                       @Value("${GEMINI_MODEL:}") String model) {
        this.key = key.strip();
        this.model = model.matches("[a-zA-Z0-9][a-zA-Z0-9._-]{0,127}") ? model : "";
    }

    boolean enabled() {
        return !key.isBlank() && !model.isEmpty();
    }
}
