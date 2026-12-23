package com.aicte.smartverify.anomaly.service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.springframework.stereotype.Service;

@Service
class GeminiService {
    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5)).build();

    String generate(GeminiClientConfig config, String payload) throws IOException, InterruptedException {
        var uri = URI.create("https://generativelanguage.googleapis.com/v1beta/models/"
                + config.model + ":generateContent");
        var request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(20))
                .header("x-goog-api-key", config.key)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(payload)).build();
        var response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) throw new IOException();
        return response.body();
    }
}
