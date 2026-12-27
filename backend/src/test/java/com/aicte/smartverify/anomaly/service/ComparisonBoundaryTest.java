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
}
