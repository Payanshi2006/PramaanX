package com.aicte.smartverify.anomaly.service;

import com.aicte.smartverify.anomaly.entity.*;
import java.util.*;

final class FieldRules {
    static Map<String, String> extract(String text) {
        var fields = new LinkedHashMap<String, String>();
        if (text == null) return fields;
        for (String line : text.lines().toList()) {
            String[] parts = line.split("[:=：]|\\s+[-–]\\s+", 2);
            if (parts.length != 2) continue;
            String key = switch (InstitutionNames.normalize(parts[0].replace('_', ' '))) {
                case "college name", "name of the institution", "institution name", "name of institution", "institute name" -> "institution_name";
                case "address", "institution address" -> "address";
                case "valid until", "valid till", "expiry date", "valid to" -> "valid_until";
                case "issue date", "date of issue", "issued on" -> "issue_date";
                case "certificate id", "certificate number", "certificate no.", "certificate no" -> "certificate_id";
                case "registration no.", "registration no", "registration id", "registration number" -> "registration_id";
                default -> null;
            };
            if (key != null) {
                // OCR may repeat a blank header before the populated field.
                fields.merge(key, parts[1].strip(), (first, next) -> first.isBlank() ? next : first);
            }
        }
        return fields;
    }

    static List<Anomaly> compare(DocumentComparison pair, Map<String, String> left, Map<String, String> right) {
        var issues = new ArrayList<Anomaly>();
        var keys = new TreeSet<>(left.keySet());
        keys.addAll(right.keySet());
        for (String key : keys) {
            String a = left.getOrDefault(key, "");
            String b = right.getOrDefault(key, "");
            String reason = difference(key, a, b);
            if (reason == null) continue;
            var issue = new Anomaly();
            issue.setComparison(pair);
            issue.setFieldName(key);
            issue.setAnomalyType(reason);
            issue.setSeverity(switch (reason) {
                case "UNREADABLE" -> AnomalySeverity.LOW;
                case "MISMATCH" -> key.endsWith("_id") ? AnomalySeverity.HIGH : AnomalySeverity.MEDIUM;
                default -> AnomalySeverity.MEDIUM;
            });
            issue.setEvidence(FindingEvidence.build(key, pair.getLeftVersionId(), pair.getRightVersionId(), a, b));
            issues.add(issue);
        }
        return issues;
    }

    private static String difference(String key, String a, String b) {
        if (a.isBlank() || b.isBlank()) return "MISSING";
        if (key.equals("valid_until") || key.equals("issue_date")) {
            var first = DateConsistency.parse(a);
            var second = DateConsistency.parse(b);
            if (first.isEmpty() || second.isEmpty()) return "UNREADABLE";
            return first.equals(second) ? null : "MISMATCH";
        }
        boolean same = switch (key) {
            case "address" -> AddressSimilarity.matches(a, b);
            case "institution_name" -> InstitutionNames.normalize(a).equals(InstitutionNames.normalize(b));
            default -> CertificateIds.matches(a, b);
        };
        return same ? null : "MISMATCH";
    }
}
