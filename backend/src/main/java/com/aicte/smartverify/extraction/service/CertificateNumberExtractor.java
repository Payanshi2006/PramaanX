package com.aicte.smartverify.extraction.service;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Extracts AICTE/official certificate, approval, LOA/EOA, NOC, and reference numbers.
 */
@Component
public class CertificateNumberExtractor {

    private static final List<Pattern> SPECIFIC_PATTERNS = List.of(
            Pattern.compile("(?im)\\b((?:AICTE|EOA|LOA|NOC|COA|PCI|UGC|NAAC)[/\\-][A-Z0-9][A-Z0-9/_\\-.]{3,48})\\b"),
            Pattern.compile("(?im)(?:F\\.\\s*No\\.?|File\\s*No\\.?)\\s*[:\\-]?\\s*([A-Z0-9][A-Z0-9/_\\-.]{4,48})"),
            Pattern.compile("(?im)(?:certificate\\s*(?:no\\.?|number|#)|cert\\.?\\s*(?:no\\.?|number|#))\\s*[:\\-]?\\s*([A-Z0-9][A-Z0-9/_\\-.]{3,48})"),
            Pattern.compile("(?im)(?:approval\\s*(?:no\\.?|number|id)|registration\\s*(?:no\\.?|number)|affiliation\\s*(?:no\\.?|number))\\s*[:\\-]?\\s*([A-Z0-9][A-Z0-9/_\\-.]{3,48})"),
            Pattern.compile("(?im)(?:ref(?:erence)?\\s*(?:no\\.?|number|#))\\s*[:\\-]?\\s*([A-Z0-9][A-Z0-9/_\\-.]{3,48})")
    );

    private static final int MIN_LENGTH = 4;
    private static final int MAX_LENGTH = 64;

    public Optional<String> extract(String rawText) {
        if (rawText == null || rawText.isBlank()) {
            return Optional.empty();
        }
        String normalized = rawText.replace("\r\n", "\n").replace('\r', '\n');
        for (Pattern pattern : SPECIFIC_PATTERNS) {
            Matcher matcher = pattern.matcher(normalized);
            while (matcher.find()) {
                String candidate = sanitize(matcher.group(1));
                if (isPlausible(candidate)) {
                    return Optional.of(candidate);
                }
            }
        }
        return Optional.empty();
    }

    String sanitize(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.trim()
                .replaceAll("\\s+", "")
                .replaceAll("[.,;:)_\\-]+$", "")
                .replaceAll("^[.,;:(]+", "");
    }

    boolean isPlausible(String candidate) {
        if (candidate == null || candidate.length() < MIN_LENGTH || candidate.length() > MAX_LENGTH) {
            return false;
        }
        boolean hasDigit = false;
        boolean hasAlpha = false;
        for (int i = 0; i < candidate.length(); i++) {
            char c = candidate.charAt(i);
            if (Character.isDigit(c)) hasDigit = true;
            if (Character.isLetter(c)) hasAlpha = true;
        }
        return hasDigit && (hasAlpha || candidate.length() >= 6);
    }
}
