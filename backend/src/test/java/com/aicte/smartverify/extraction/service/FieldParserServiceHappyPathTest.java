package com.aicte.smartverify.extraction.service;

import com.aicte.smartverify.extraction.dto.ParsedFields;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class FieldParserServiceHappyPathTest {

    private final DateParserUtil dateParserUtil = new DateParserUtil();
    private final CertificateNumberExtractor certificateNumberExtractor = new CertificateNumberExtractor();
    private final ConfidenceScoreCalculator confidenceScoreCalculator = new ConfidenceScoreCalculator(dateParserUtil);
    private final UnreadableScanFlagger unreadableScanFlagger = new UnreadableScanFlagger();
    private final FieldParserService fieldParserService = new FieldParserService(
            dateParserUtil,
            certificateNumberExtractor,
            confidenceScoreCalculator
    );

    @Test
    void extractsAllKeyFieldsAndMarksCleanCertificateReadable() {
        String sampleText = """
                All India Council for Technical Education
                Extension of Approval (EOA) Letter
                F.No: AICTE/EOA/2025-26/1-987654321
                Institution Name: National Institute of Engineering & Technology
                Address: Sector 14, Knowledge Park III, Greater Noida, Uttar Pradesh 201306
                Issue Date: 15/05/2025
                Valid Upto: 14 May 2026
                """;

        ParsedFields parsed = fieldParserService.parse(sampleText);

        assertThat(parsed.institutionName()).isEqualTo("National Institute of Engineering & Technology");
        assertThat(parsed.certificateNumber()).isEqualTo("AICTE/EOA/2025-26/1-987654321");
        assertThat(parsed.issueDate()).isEqualTo(LocalDate.of(2025, 5, 15));
        assertThat(parsed.expiryDate()).isEqualTo(LocalDate.of(2026, 5, 14));
        assertThat(parsed.address()).contains("Greater Noida");
        assertThat(parsed.confidenceScore()).isGreaterThanOrEqualTo(0.90);
        assertThat(parsed.lowConfidence()).isFalse();
        assertThat(parsed.warnings()).isEmpty();

        UnreadableScanFlagger.FlagResult readability =
                unreadableScanFlagger.evaluate(sampleText, parsed, false);
        assertThat(readability.readable()).isTrue();
        assertThat(readability.reasons()).isEmpty();
    }

    @Test
    void flagsBlankOrNoisyTextAsUnreadableWithLowConfidence() {
        ParsedFields empty = fieldParserService.parse("   ");
        assertThat(empty.confidenceScore()).isEqualTo(0.0);
        assertThat(empty.lowConfidence()).isTrue();

        UnreadableScanFlagger.FlagResult unreadable =
                unreadableScanFlagger.evaluate("~~~###@@@^^^", empty, true);
        assertThat(unreadable.readable()).isFalse();
        assertThat(unreadable.reasons()).isNotEmpty();
    }
}
