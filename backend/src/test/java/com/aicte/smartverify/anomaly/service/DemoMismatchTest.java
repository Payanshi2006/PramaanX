package com.aicte.smartverify.anomaly.service;

import com.aicte.smartverify.anomaly.entity.*;
import com.aicte.smartverify.extraction.service.PdfBoxTextExtractor;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DemoMismatchTest {
    private Map<String, String> fields(String file) {
        var pages = new PdfBoxTextExtractor().extractPages(Path.of("../sample-data/m3", file));
        return FieldRules.extract(String.join("\n", pages));
    }

    @Test
    void onlyLeadingZerosDiffer() {
        var pair = new DocumentComparison();
        pair.setLeftVersionId(1L);
        pair.setRightVersionId(2L);
        var first = fields("affiliation.pdf");
        assertEquals(4, first.size());
        assertEquals("0012", first.get("registration_id"));
        assertTrue(FieldRules.compare(pair, first, fields("renamed_copy.pdf")).isEmpty());
        var rows = FieldRules.compare(pair, first, fields("land_mismatch.pdf"));
        assertEquals(1, rows.size());
        assertEquals("registration_id", rows.getFirst().getFieldName());
        assertEquals("MISMATCH", rows.getFirst().getAnomalyType());
        assertEquals(AnomalySeverity.HIGH, rows.getFirst().getSeverity());
    }
}
