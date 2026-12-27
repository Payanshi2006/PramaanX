package com.aicte.smartverify.extraction.service;

import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoField;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses common Indian/official certificate date formats into {@link LocalDate}.
 */
@Component
public class DateParserUtil {

    private static final Pattern ORDINAL_SUFFIX = Pattern.compile("\\b(\\d{1,2})(?:st|nd|rd|th)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern EMBEDDED_DATE = Pattern.compile(
            "([0-9]{1,4}\\s*[/\\-.]\\s*[0-9]{1,2}\\s*[/\\-.]\\s*[0-9]{2,4}"
                    + "|[0-9]{1,2}\\s*[/\\-.]\\s*[A-Za-z]{3,9}\\s*[/\\-.]\\s*[0-9]{2,4}"
                    + "|[0-9]{1,2}\\s+[A-Za-z]{3,9},?\\s+[0-9]{4}"
                    + "|[A-Za-z]{3,9}\\s+[0-9]{1,2},?\\s+[0-9]{4})"
    );

    private static final List<DateTimeFormatter> FORMATTERS = List.of(
            strict("uuuu-MM-dd"),
            strict("uuuu-M-d"),
            strict("uuuu/MM/dd"),
            strict("uuuu/M/d"),
            strict("uuuu.MM.dd"),
            strict("dd/MM/uuuu"),
            strict("d/M/uuuu"),
            strict("dd-MM-uuuu"),
            strict("d-M-uuuu"),
            strict("dd.MM.uuuu"),
            strict("d.M.uuuu"),
            strict("dd MMM uuuu"),
            strict("d MMM uuuu"),
            strict("dd MMM, uuuu"),
            strict("d MMM, uuuu"),
            strict("dd MMMM uuuu"),
            strict("d MMMM uuuu"),
            strict("dd MMMM, uuuu"),
            strict("d MMMM, uuuu"),
            strict("MMM d, uuuu"),
            strict("MMM dd, uuuu"),
            strict("MMMM d, uuuu"),
            strict("MMMM dd, uuuu"),
            strict("dd-MMM-uuuu"),
            strict("d-MMM-uuuu"),
            strict("dd/MMM/uuuu"),
            strict("d/MMM/uuuu"),
            strict("dd.MMM.uuuu"),
            strict("d.MMM.uuuu"),
            strictTwoDigitYear("dd/MM/", "/"),
            strictTwoDigitYear("d/M/", "/"),
            strictTwoDigitYear("dd-MM-", "-"),
            strictTwoDigitYear("d-M-", "-"),
            strictTwoDigitYear("dd.MM.", "."),
            strictTwoDigitYear("d.M.", "."),
            strictTwoDigitYear("dd-MMM-", "-"),
            strictTwoDigitYear("d-MMM-", "-")
    );

    private static final int MIN_VALID_YEAR = 1950;
    private static final int MAX_VALID_YEAR = 2100;

    public Optional<LocalDate> parse(String rawValue) {
        if (rawValue == null || rawValue.isBlank()) {
            return Optional.empty();
        }
        String candidate = normalize(rawValue);
        Optional<LocalDate> direct = tryFormatters(candidate);
        if (direct.isPresent()) {
            return direct;
        }
        Matcher matcher = EMBEDDED_DATE.matcher(candidate);
        while (matcher.find()) {
            Optional<LocalDate> embedded = tryFormatters(normalize(matcher.group(1)));
            if (embedded.isPresent()) {
                return embedded;
            }
        }
        return Optional.empty();
    }

    public boolean isValidDateRange(LocalDate issueDate, LocalDate expiryDate) {
        if (issueDate == null || expiryDate == null) {
            return true;
        }
        return !expiryDate.isBefore(issueDate);
    }

    private Optional<LocalDate> tryFormatters(String text) {
        for (DateTimeFormatter formatter : FORMATTERS) {
            try {
                LocalDate parsed = LocalDate.parse(text, formatter);
                if (parsed.getYear() >= MIN_VALID_YEAR && parsed.getYear() <= MAX_VALID_YEAR) {
                    return Optional.of(parsed);
                }
            } catch (DateTimeParseException ignored) {
                // Try next known format.
            }
        }
        return Optional.empty();
    }

    private String normalize(String raw) {
        String cleaned = ORDINAL_SUFFIX.matcher(raw.trim()).replaceAll("$1");
        return cleaned
                .replaceAll("\\s+", " ")
                .replaceAll("\\s*([/\\-.])\\s*", "$1")
                .replaceAll("[,;.]+$", "")
                .trim();
    }

    private static DateTimeFormatter strict(String pattern) {
        return new DateTimeFormatterBuilder()
                .parseCaseInsensitive()
                .appendPattern(pattern)
                .toFormatter(Locale.ENGLISH)
                .withResolverStyle(ResolverStyle.STRICT);
    }

    private static DateTimeFormatter strictTwoDigitYear(String prefixPattern, String ignoredSeparator) {
        return new DateTimeFormatterBuilder()
                .parseCaseInsensitive()
                .appendPattern(prefixPattern)
                .appendValueReduced(ChronoField.YEAR, 2, 2, 1950)
                .toFormatter(Locale.ENGLISH)
                .withResolverStyle(ResolverStyle.STRICT);
    }
}
