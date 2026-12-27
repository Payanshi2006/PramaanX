package com.aicte.smartverify.extraction.service;

import com.aicte.smartverify.extraction.dto.ParsedFields;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Extracts structured key fields (institution name, certificate number, issue/expiry dates,
 * and address) from raw OCR or PDF text using deterministic regex rules.
 */
@Service
@RequiredArgsConstructor
public class FieldParserService {

    private static final List<Pattern> INSTITUTION_PATTERNS = List.of(
            Pattern.compile("(?im)^\\s*(?:institution\\s+name|name\\s+of\\s+(?:the\\s+)?(?:institution|institute|college|university)|applicant\\s+institution|institute\\s+name|college\\s+name|university\\s+name)\\s*[:\\-;|]\\s*(.+)$"),
            Pattern.compile("(?im)^\\s*(?:this\\s+is\\s+to\\s+certify\\s+that|approval\\s+(?:is\\s+)?granted\\s+to|in\\s+favou?r\\s+of|awarded\\s+to|issued\\s+to|granted\\s+to|certifies\\s+that)\\s+([A-Z][A-Za-z0-9&.,'()\\-\\s]{4,140}?)(?:\\s+(?:has|have|is|are|located|situated|vide|bearing)|\\.|,|$)"),
            Pattern.compile("(?m)^\\s*([A-Z][A-Za-z0-9&.,'()\\-\\s]{4,100}\\b(?:Institute\\s+of\\s+[A-Za-z\\s]+|College\\s+of\\s+[A-Za-z\\s]+|University|Polytechnic))\\s*$")
    );

    private static final List<Pattern> ADDRESS_PATTERNS = List.of(
            Pattern.compile("(?im)^\\s*(?:registered\\s+address|campus\\s+address|institution\\s+address|postal\\s+address|address)\\s*[:\\-]\\s*(.+)$"),
            Pattern.compile("(?im)^\\s*(?:located\\s+at|situated\\s+at)\\s+(.{10,200}?)(?:\\.?\\s*)$")
    );

    private static final String DATE_TOKEN =
            "(?:[0-9]{1,4}\\s*[/\\-.]\\s*[0-9]{1,2}\\s*[/\\-.]\\s*[0-9]{2,4}"
                    + "|[0-9]{1,2}\\s*[/\\-.]\\s*[A-Za-z]{3,9}\\s*[/\\-.]\\s*[0-9]{2,4}"
                    + "|[0-9]{1,2}(?:st|nd|rd|th)?\\s+[A-Za-z]{3,9},?\\s+[0-9]{4}"
                    + "|[A-Za-z]{3,9}\\s+[0-9]{1,2}(?:st|nd|rd|th)?,?\\s+[0-9]{4})";

    private static final List<Pattern> ISSUE_DATE_PATTERNS = List.of(
            Pattern.compile("(?im)(?:date\\s+of\\s+issue|issue\\s+date|issued\\s+on|effective\\s+from|valid\\s+from|d\\.o\\.i\\.?|dated|dt\\.?)\\s*[:\\-;]?\\s*(" + DATE_TOKEN + ")"),
            Pattern.compile("(?im)^\\s*date\\s*[:\\-;]\\s*(" + DATE_TOKEN + ")")
    );

    private static final List<Pattern> EXPIRY_DATE_PATTERNS = List.of(
            Pattern.compile("(?im)(?:valid\\s+(?:upto|up\\s+to|till|until|through)|expiry\\s+date|date\\s+of\\s+expiry|expires\\s+on|effective\\s+(?:till|until)|expiration\\s+date)\\s*[:\\-;]?\\s*(" + DATE_TOKEN + ")"),
            Pattern.compile("(?im)valid\\s+from\\s+" + DATE_TOKEN + "\\s+(?:to|till|until|\\-)\\s*(" + DATE_TOKEN + ")")
    );

    private static final int MAX_INSTITUTION_LENGTH = 180;
    private static final int MAX_ADDRESS_LENGTH = 300;

    private final DateParserUtil dateParserUtil;
    private final CertificateNumberExtractor certificateNumberExtractor;
    private final ConfidenceScoreCalculator confidenceScoreCalculator;

    public ParsedFields parse(String rawText) {
        if (rawText == null || rawText.isBlank()) {
            return ParsedFields.empty("No text available for field parsing");
        }

        String normalized = normalizeLineEndings(rawText);
        List<String> warnings = new ArrayList<>();

        String institutionName = cleanValue(firstMatch(normalized, INSTITUTION_PATTERNS), MAX_INSTITUTION_LENGTH);
        String address = extractAddress(normalized);
        String certificateNumber = certificateNumberExtractor.extract(normalized).orElse(null);

        LocalDate issueDate = dateParserUtil.parse(extractIssueDateRaw(normalized)).orElse(null);
        LocalDate expiryDate = dateParserUtil.parse(extractExpiryDateRaw(normalized)).orElse(null);

        if (institutionName == null) {
            warnings.add("Institution name could not be identified");
        }
        if (certificateNumber == null) {
            warnings.add("Certificate number could not be identified");
        }
        if (issueDate == null) {
            warnings.add("Issue date could not be parsed");
        }
        if (expiryDate == null) {
            warnings.add("Expiry date could not be parsed");
        }
        if (address == null) {
            warnings.add("Address could not be identified");
        }
        if (!dateParserUtil.isValidDateRange(issueDate, expiryDate)) {
            warnings.add("Expiry date is earlier than issue date");
        }

        double score = confidenceScoreCalculator.calculate(
                normalized, institutionName, certificateNumber, issueDate, expiryDate, address);
        return new ParsedFields(
                institutionName,
                certificateNumber,
                issueDate,
                expiryDate,
                address,
                score,
                confidenceScoreCalculator.isLowConfidence(score),
                warnings
        );
    }

    String extractInstitutionName(String normalizedText) {
        return cleanValue(firstMatch(normalizedText, INSTITUTION_PATTERNS), MAX_INSTITUTION_LENGTH);
    }

    String extractAddress(String normalizedText) {
        String matched = firstMatch(normalizedText, ADDRESS_PATTERNS);
        if (matched == null) {
            return null;
        }
        return cleanValue(matched.replaceAll("\\s{2,}", " "), MAX_ADDRESS_LENGTH);
    }

    String firstMatch(String text, List<Pattern> patterns) {
        for (Pattern pattern : patterns) {
            Matcher matcher = pattern.matcher(text);
            if (matcher.find()) {
                String value = matcher.group(1);
                if (value != null && !value.isBlank()) {
                    return value.trim();
                }
            }
        }
        return null;
    }

    String extractIssueDateRaw(String normalizedText) {
        return firstMatch(normalizedText, ISSUE_DATE_PATTERNS);
    }

    String extractExpiryDateRaw(String normalizedText) {
        return firstMatch(normalizedText, EXPIRY_DATE_PATTERNS);
    }

    String normalizeLineEndings(String text) {
        return text.replace("\r\n", "\n").replace('\r', '\n');
    }

    String cleanValue(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        String cleaned = value.trim()
                .replaceAll("\\s{2,}", " ")
                .replaceAll("^[,;:|_~\\-]+\\s*", "")
                .replaceAll("[,;:|_~\\-]+$", "")
                .trim();
        if (cleaned.isBlank()) {
            return null;
        }
        return cleaned.length() > maxLength ? cleaned.substring(0, maxLength).trim() : cleaned;
    }
}
