package com.aicte.smartverify.extraction.service;

import com.aicte.smartverify.extraction.dto.ParsedFields;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class FieldParserServicePoorScanTest {

    private final DateParserUtil dateParserUtil = new DateParserUtil();
    private final CertificateNumberExtractor certificateNumberExtractor = new CertificateNumberExtractor();
    private final ConfidenceScoreCalculator confidenceScoreCalculator = new ConfidenceScoreCalculator(dateParserUtil);
    private final UnreadableScanFlagger unreadableScanFlagger = new UnreadableScanFlagger();
    private final PdfBoxTextExtractor pdfBoxTextExtractor = new PdfBoxTextExtractor();
    private final FieldParserService fieldParserService = new FieldParserService(
            dateParserUtil,
            certificateNumberExtractor,
            confidenceScoreCalculator
    );

    @Test
    void flagsBlurryNoisyScanAsUnreadableWithLowConfidence() {
        String noisyOcr = """
                ||| ~~~ ### ___
                1n$t!tut!0n ... ???
                @@ %% ^^ &&
                """;

        ParsedFields parsed = fieldParserService.parse(noisyOcr);
        UnreadableScanFlagger.FlagResult readability =
                unreadableScanFlagger.evaluate(noisyOcr, parsed, true);

        assertThat(parsed.lowConfidence()).isTrue();
        assertThat(parsed.confidenceScore()).isLessThan(0.60);
        assertThat(readability.readable()).isFalse();
        assertThat(readability.summary()).isNotBlank();
    }

    @Test
    void parsesAlternateIndianDateFormatsAndNoisySeparators() {
        assertThat(dateParserUtil.parse("2nd June, 2025")).contains(LocalDate.of(2025, 6, 2));
        assertThat(dateParserUtil.parse("15-05-25")).contains(LocalDate.of(2025, 5, 15));
        assertThat(dateParserUtil.parse("01 . 07 . 2026")).contains(LocalDate.of(2026, 7, 1));
        assertThat(dateParserUtil.parse("14.Aug.2025")).contains(LocalDate.of(2025, 8, 14));

        String text = """
                Name of the Institute; Sunrise College of Engineering|
                Dt. 05 / 08 / 2025
                Valid from 01/04/2025 to 31/03/2026
                """;
        ParsedFields parsed = fieldParserService.parse(text);

        assertThat(parsed.institutionName()).isEqualTo("Sunrise College of Engineering");
        assertThat(parsed.issueDate()).isEqualTo(LocalDate.of(2025, 8, 5));
        assertThat(parsed.expiryDate()).isEqualTo(LocalDate.of(2026, 3, 31));
    }

    @Test
    void extractsInstitutionNameFromCertificationPhrasing() {
        String text = """
                This is to certify that Bharati Institute of Technology has complied with all norms.
                Issue Date: 10-01-2025
                Valid Till: 09-01-2027
                """;
        ParsedFields parsed = fieldParserService.parse(text);

        assertThat(parsed.institutionName()).isEqualTo("Bharati Institute of Technology");
        assertThat(parsed.issueDate()).isEqualTo(LocalDate.of(2025, 1, 10));
        assertThat(parsed.expiryDate()).isEqualTo(LocalDate.of(2027, 1, 9));
    }

    @Test
    void formatsMultiPagePdfTextWithPageHeaders() {
        String formatted = pdfBoxTextExtractor.formatPages(List.of("Page one text", "", "Page three text"));
        assertThat(formatted).isEqualTo("--- Page 1 ---\nPage one text\n\n--- Page 3 ---\nPage three text");
    }
}
