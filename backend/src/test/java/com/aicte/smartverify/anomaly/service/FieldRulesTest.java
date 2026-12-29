package com.aicte.smartverify.anomaly.service;

import com.aicte.smartverify.anomaly.entity.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import static com.aicte.smartverify.anomaly.entity.AnomalyStatus.*;
import static org.junit.jupiter.api.Assertions.*;

class FieldRulesTest {
    @Test
    void blankHeaderDoesNotHideFirstPopulatedAlias() {
        var text = "Registration ID:\nRegistration number: 0012\nRegistration ID: 7777";
        assertTrue(compare(text, "Registration ID: 0012").isEmpty());
        var rows = compare("Registration ID: 12", text);
        assertEquals(1, rows.size());
        assertEquals("MISMATCH", rows.getFirst().getAnomalyType());
        assertEquals(AnomalySeverity.HIGH, rows.getFirst().getSeverity());
        assertEquals("MISSING", compare("Registration ID:\nRegistration ID:", text).getFirst().getAnomalyType());
    }

    private List<Anomaly> compare(String first, String second) {
        var pair = new DocumentComparison();
        pair.setLeftVersionId(11L);
        pair.setRightVersionId(15L);
        return FieldRules.compare(pair, FieldRules.extract(first), FieldRules.extract(second));
    }

    @Test
    void ignoresFormattingButPreservesMeaning() {
        assertTrue(compare("Institution Name: ABC  College\nAddress: 12 Hill Rd, Delhi\nValid until: 2027-06-21",
                "institution_name = abc college\nAddress: Delhi 12 Hill Road\nExpiry Date: 21/06/2027").isEmpty());
    }

    @Test
    void changedNamesAndCertificateIdsAreSeparateOpenFindings() {
        var rows = compare("Institution Name: College A\nCertificate ID: 00123456",
                "Institution Name: College B\nCertificate No.: 123456");
        assertEquals(2, rows.size());
        var byField = rows.stream().collect(java.util.stream.Collectors.toMap(Anomaly::getFieldName, row -> row));
        var certificate = byField.get("certificate_id");
        assertEquals(AnomalySeverity.HIGH, certificate.getSeverity());
        assertEquals(AnomalySeverity.MEDIUM, byField.get("institution_name").getSeverity());
        assertTrue(rows.stream().allMatch(row -> row.getStatus() == OPEN));
        assertFalse(certificate.getEvidence().contains("123456"));
        var evidence = GeminiPrompt.JSON.readTree(certificate.getEvidence());
        assertEquals(15L, evidence.get("rightVersionId").asLong());
        assertEquals("MISMATCH", compare("Certificate ID: a1", "Certificate ID: A1").getFirst().getAnomalyType());
    }

    @Test
    void numericAddressChangesOverrideHighOverlap() {
        assertFalse(AddressSimilarity.matches("12 college road west block old new delhi campus india",
                "13 college road west block old new delhi campus india"));
        assertEquals("MISMATCH", compare("Address: Delhi", "Address: Mumbai").getFirst().getAnomalyType());
    }

    @Test
    void ambiguousOrInvalidDateIsNotAnAssertedMismatch() {
        assertEquals("UNREADABLE", compare("Valid until: 01/02/2027", "Valid until: 2027-02-01")
                .getFirst().getAnomalyType());
        assertTrue(DateConsistency.parse("2027-02-29").isEmpty());
        assertEquals("MISMATCH", compare("Issue date: 2027-01-01", "Issue date: 2027-01-02")
                .getFirst().getAnomalyType());
    }

    @Test
    void missingIdIsMediumAndUnrelatedTextIsIgnored() {
        var row = compare("Registration ID: 0012\nPhone: private", "Registration ID: ").getFirst();
        assertEquals("MISSING", row.getAnomalyType());
        assertEquals(AnomalySeverity.MEDIUM, row.getSeverity());
        assertTrue(FieldRules.extract("Phone: private").isEmpty());
    }

    @Test
    void reviewCannotSkipStepsOrReopenFinalDecisions() {
        assertTrue(AnomalyWorkflow.allowed(OPEN, IN_REVIEW));
        assertTrue(AnomalyWorkflow.allowed(IN_REVIEW, DISMISSED));
        assertTrue(AnomalyWorkflow.allowed(IN_REVIEW, CONFIRMED));
        assertTrue(AnomalyWorkflow.allowed(CONFIRMED, RESOLVED));
        assertFalse(AnomalyWorkflow.allowed(OPEN, CONFIRMED));
        assertFalse(AnomalyWorkflow.allowed(DISMISSED, IN_REVIEW));
        assertFalse(AnomalyWorkflow.allowed(RESOLVED, OPEN));
    }
}
