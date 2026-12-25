package com.aicte.smartverify.extraction.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/**
 * Calculates a weighted extraction confidence score (0.0 to 1.0) based on
 * extracted field completeness, text cleanliness, and date-range consistency.
 */
@Component
@RequiredArgsConstructor
public class ConfidenceScoreCalculator {

    public static final double LOW_CONFIDENCE_THRESHOLD = 0.60;

    private static final double WEIGHT_INSTITUTION = 0.25;
    private static final double WEIGHT_CERT_NUMBER = 0.25;
    private static final double WEIGHT_ISSUE_DATE = 0.15;
    private static final double WEIGHT_EXPIRY_DATE = 0.15;
    private static final double WEIGHT_ADDRESS = 0.10;
    private static final double WEIGHT_TEXT_QUALITY = 0.10;

    private static final double DATE_RANGE_PENALTY = 0.15;

    private final DateParserUtil dateParserUtil;

    public double calculate(
            String rawText,
            String institutionName,
            String certificateNumber,
            LocalDate issueDate,
            LocalDate expiryDate,
            String address
    ) {
        if (rawText == null || rawText.isBlank()) {
            return 0.0;
        }

        double score = 0.0;
        if (isPresent(institutionName)) {
            score += WEIGHT_INSTITUTION;
        }
        if (isPresent(certificateNumber)) {
            score += WEIGHT_CERT_NUMBER;
        }
        if (issueDate != null) {
            score += WEIGHT_ISSUE_DATE;
        }
        if (expiryDate != null) {
            score += WEIGHT_EXPIRY_DATE;
        }
        if (isPresent(address)) {
            score += WEIGHT_ADDRESS;
        }

        score += WEIGHT_TEXT_QUALITY * textQualityRatio(rawText);

        if (!dateParserUtil.isValidDateRange(issueDate, expiryDate)) {
            score -= DATE_RANGE_PENALTY;
        }

        double clamped = Math.max(0.0, Math.min(1.0, score));
        return BigDecimal.valueOf(clamped).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    public boolean isLowConfidence(double score) {
        return score < LOW_CONFIDENCE_THRESHOLD;
    }

    double textQualityRatio(String rawText) {
        int readableChars = 0;
        int totalNonSpace = 0;
        for (int i = 0; i < rawText.length(); i++) {
            char c = rawText.charAt(i);
            if (!Character.isWhitespace(c)) {
                totalNonSpace++;
                if (Character.isLetterOrDigit(c) || ".,;:/-()&'\"#".indexOf(c) >= 0) {
                    readableChars++;
                }
            }
        }
        if (totalNonSpace == 0) {
            return 0.0;
        }
        return (double) readableChars / totalNonSpace;
    }

    private boolean isPresent(String value) {
        return value != null && !value.isBlank();
    }
}
