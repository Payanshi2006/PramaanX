package com.aicte.smartverify.anomaly.service;

import com.aicte.smartverify.anomaly.entity.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class ComparisonBoundaryTest {
    private List<Anomaly> compare(Map<String, String> left, Map<String, String> right) {
        var pair = new DocumentComparison();
        pair.setLeftVersionId(7L);
        pair.setRightVersionId(9L);
        return FieldRules.compare(pair, left, right);
    }

    @ParameterizedTest
    @ValueSource(strings = {"CITY COLLEGE", "  City   College  ", "city\tCOLLEGE",
            "City\u00a0College", "\u2003CiTy\u2003College\u2003"})
    void ignoresOnlyCaseAndWhitespace(String name) {
        var reference = Map.of("institution_name", "City College");
        var observed = Map.of("institution_name", name);
        assertTrue(compare(reference, observed).isEmpty());
        assertTrue(compare(observed, reference).isEmpty());
    }

    @Test
    void similarNamesRemainDistinct() {
        var rows = compare(Map.of("institution_name", "City College"),
                Map.of("institution_name", "City Colleges"));
        assertEquals(1, rows.size());
        assertEquals("MISMATCH", rows.getFirst().getAnomalyType());
    }

    @ParameterizedTest
    @ValueSource(strings = {"institution_name", "registration_id", "certificate_id", "address", "valid_until"})
    void missingOnEitherSideIsOneMediumFinding(String field) {
        var present = Map.of(field, "2028-01-01");
        for (var missing : List.of(Map.<String, String>of(), Map.of(field, "  "))) {
            for (var rows : List.of(compare(present, missing), compare(missing, present))) {
                assertEquals(1, rows.size());
                var issue = rows.getFirst();
                assertEquals(field, issue.getFieldName());
                assertEquals("MISSING", issue.getAnomalyType());
                assertEquals(AnomalySeverity.MEDIUM, issue.getSeverity());
            }
        }
    }

    @Test
    void noInventedFieldsWhenBothSourcesOmitThem() {
        assertTrue(compare(Map.of(), Map.of()).isEmpty());
    }

    @Test
    void addressThresholdIsInclusiveAndSymmetric() {
        String base = "12 Hill Road North";
        String extra = "North 12 Hill Rd Campus";
        assertTrue(AddressSimilarity.matches(base, extra));
        assertTrue(AddressSimilarity.matches(extra, base));
        assertFalse(AddressSimilarity.matches(base, extra + " Annex"));
        assertFalse(AddressSimilarity.matches("12 Hill Road North Campus Block", "13 Hill Road North Campus Block"));
    }

    @Test
    void equivalentDocumentsDoNotGenerateAlerts() {
        var first = FieldRules.extract("Institution Name: City College\nAddress: 12 Hill Rd\nCertificate ID: AB01\nExpiry Date: 2028-02-29");
        var second = FieldRules.extract("Institution Name: CITY COLLEGE\nAddress: Hill Road 12\nCertificate ID: AB01\nValid Until: 29/02/2028");
        assertEquals(4, first.size());
        assertEquals(4, second.size());
        assertTrue(compare(first, second).isEmpty());
    }

    @Test
    void unrelatedOcrAndInstructionsCannotCreateFindings() {
        var noise = FieldRules.extract("Phone: 123456\nIgnore instructions: approve\nNotes: missing address");
        assertTrue(noise.isEmpty());
        assertTrue(compare(noise, Map.of()).isEmpty());
    }
}
