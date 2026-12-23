package com.aicte.smartverify.document.service;

import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.UUID;

@Component
public class StorageKeyGenerator {

    private static final int MAX_FILENAME_LENGTH = 255;

    private static final Map<String, String> MIME_TO_EXTENSION = Map.of(
            "application/pdf", "pdf",
            "image/jpeg", "jpg",
            "image/png", "png"
    );

    public String generateStorageKey(String mimeType) {
        String extension = MIME_TO_EXTENSION.get(mimeType);
        if (extension == null) {
            throw new IllegalArgumentException("Unsupported MIME type for storage key generation: " + mimeType);
        }
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        return String.format("%d/%02d/%s.%s", today.getYear(), today.getMonthValue(), UUID.randomUUID(), extension);
    }

    public String sanitizeOriginalFilename(String rawFilename) {
        if (rawFilename == null || rawFilename.isBlank()) {
            return "document";
        }
        String normalized = rawFilename.replace('\\', '/');
        int lastSlash = normalized.lastIndexOf('/');
        String leaf = lastSlash >= 0 ? normalized.substring(lastSlash + 1) : normalized;
        String cleaned = leaf.replaceAll("[\\p{Cntrl}]", "").trim();
        if (cleaned.isEmpty() || ".".equals(cleaned) || "..".equals(cleaned)) {
            return "document";
        }
        if (cleaned.length() > MAX_FILENAME_LENGTH) {
            return cleaned.substring(0, MAX_FILENAME_LENGTH);
        }
        return cleaned;
    }
}
