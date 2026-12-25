package com.aicte.smartverify.anomaly.service;

import java.util.Locale;

final class InstitutionNames {
    static String normalize(String value) {
        return value.replaceAll("(?U)\\s+", " ").strip().toLowerCase(Locale.ROOT);
    }
}
