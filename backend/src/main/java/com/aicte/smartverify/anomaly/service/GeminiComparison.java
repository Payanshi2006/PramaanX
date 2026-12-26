package com.aicte.smartverify.anomaly.service;

import java.io.IOException;
import java.net.http.HttpTimeoutException;
import java.util.Map;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;

@Component
record GeminiComparison(GeminiClientConfig config, GeminiService client) {
    record Result(String json, String error) {
        @Override
        public String toString() {
            return error == null ? "GeminiResult[success]" : "GeminiResult[failed]";
        }
    }

    String modelName() {
        return config.model.isEmpty() ? "unconfigured" : config.model;
    }

    Result run(Map<String, GeminiInput> source) {
        if (!config.enabled()) return new Result(null, "AI_UNAVAILABLE");
        Map<String, GeminiInput> fields;
        try {
            fields = GeminiInput.filter(source);
        } catch (IllegalArgumentException invalid) {
            return new Result(null, "INVALID_INPUT");
        }
        try {
            String response = generateWithRetry(GeminiPrompt.build(fields));
            return new Result(GeminiValidator.validate(response, fields), null);
        } catch (HttpTimeoutException timeout) {
            return new Result(null, "TIMEOUT");
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return new Result(null, "INTERRUPTED");
        } catch (IOException unavailable) {
            return new Result(null, "AI_UNAVAILABLE");
        } catch (JacksonException | IllegalArgumentException invalid) {
            return new Result(null, "INVALID_RESPONSE");
        }
    }

    private String generateWithRetry(String prompt) throws IOException, InterruptedException {
        try {
            return client.generate(config, prompt);
        } catch (HttpTimeoutException firstTimeout) {
            // Retry the same filtered request once. Persist only the final outcome.
            return client.generate(config, prompt);
        }
    }
}
