package com.aicte.smartverify.anomaly.service;

import java.time.LocalDate;
import java.time.format.*;
import java.util.*;

final class DateConsistency {
    static Optional<LocalDate> parse(String value) {
        var dates = new HashSet<LocalDate>();
        for (String pattern : List.of("uuuu-M-d", "d-M-uuuu", "M-d-uuuu", "d MMM uuuu", "d MMMM uuuu")) {
            try {
                var format = new DateTimeFormatterBuilder().parseCaseInsensitive()
                        .appendPattern(pattern).toFormatter(Locale.ENGLISH).withResolverStyle(ResolverStyle.STRICT);
                dates.add(LocalDate.parse(value.strip().replace('/', '-'), format));
            } catch (DateTimeParseException ignored) {
                // Only accept a single distinct interpretation across formats.
            }
        }
        return dates.size() == 1 ? dates.stream().findFirst() : Optional.empty();
    }
}
