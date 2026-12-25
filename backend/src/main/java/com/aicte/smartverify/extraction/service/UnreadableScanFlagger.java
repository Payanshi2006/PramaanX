package com.aicte.smartverify.extraction.service;

import com.aicte.smartverify.extraction.dto.ParsedFields;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Evaluates extracted text and parsed fields to flag unreadable or heavily degraded scans.
 */
@Component
public class UnreadableScanFlagger {

    private static final int MIN_READABLE_CHARS = 30;
    private static final double MIN_ALPHANUMERIC_RATIO = 0.45;
    private static final double MAX_NOISE_SYMBOL_RATIO = 0.30;
    private static final double LOW_CONFIDENCE_CUTOFF = 0.40;

    public FlagResult evaluate(String rawText, ParsedFields parsedFields, boolean scannerMarkedScanned) {
        List<String> reasons = new ArrayList<>();

        if (rawText == null || rawText.isBlank()) {
            reasons.add("No text could be extracted from the document");
            return new FlagResult(false, reasons);
        }

        String trimmed = rawText.trim();
        if (trimmed.length() < MIN_READABLE_CHARS) {
            reasons.add("Extracted text is too short (" + trimmed.length() + " characters)");
        }

        int totalNonSpace = 0;
        int alphaNum = 0;
        int noiseSymbols = 0;

        for (int i = 0; i < trimmed.length(); i++) {
            char c = trimmed.charAt(i);
            if (!Character.isWhitespace(c)) {
                totalNonSpace++;
                if (Character.isLetterOrDigit(c)) {
                    alphaNum++;
                } else if (isNoiseSymbol(c)) {
                    noiseSymbols++;
                }
            }
        }

        if (totalNonSpace > 0) {
            double alphaNumRatio = (double) alphaNum / totalNonSpace;
            double noiseRatio = (double) noiseSymbols / totalNonSpace;
            if (alphaNumRatio < MIN_ALPHANUMERIC_RATIO) {
                reasons.add("Low alphanumeric character ratio suggests heavy OCR noise");
            }
            if (noiseRatio > MAX_NOISE_SYMBOL_RATIO) {
                reasons.add("Excessive unrecognized or garbage symbols detected");
            }
        }

        if (scannerMarkedScanned && parsedFields != null && parsedFields.confidenceScore() < LOW_CONFIDENCE_CUTOFF) {
            reasons.add("Scan appears low quality with very low field extraction confidence");
        }

        return new FlagResult(reasons.isEmpty(), reasons);
    }

    private boolean isNoiseSymbol(char c) {
        return c == '\uFFFD' || "~`^|\\{}[]<>@*".indexOf(c) >= 0;
    }

    public record FlagResult(boolean readable, List<String> reasons) {
        public FlagResult {
            reasons = reasons == null ? List.of() : List.copyOf(reasons);
        }

        public String summary() {
            return String.join("; ", reasons);
        }
    }
}
