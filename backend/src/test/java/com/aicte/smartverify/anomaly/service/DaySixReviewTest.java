package com.aicte.smartverify.anomaly.service;

import com.aicte.smartverify.anomaly.controller.AnomalyController;
import com.aicte.smartverify.anomaly.entity.*;
import com.aicte.smartverify.application.entity.Application;
import com.aicte.smartverify.audit.entity.AuditAction;
import com.aicte.smartverify.audit.service.AuditService;
import com.aicte.smartverify.auth.repository.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.access.AccessDeniedException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DaySixReviewTest {
    @Test
    void missingIdentifierAndAmbiguousDateRemainSeparate() {
        var pair = new DocumentComparison();
        pair.setLeftVersionId(1L);
        pair.setRightVersionId(2L);
        var rows = FieldRules.compare(pair,
                Map.of("registration_id", "001234", "valid_until", "2028-02-29"),
                Map.of("valid_until", "02/03/2028"));
        var reasons = rows.stream().collect(java.util.stream.Collectors.toMap(
                Anomaly::getFieldName, Anomaly::getAnomalyType));
        assertEquals(Map.of("registration_id", "MISSING", "valid_until", "UNREADABLE"), reasons);
        assertTrue(rows.stream().noneMatch(row -> row.getEvidence().contains("001234")));
    }

    @Test
    @SuppressWarnings("unchecked")
    void countsIncludeEmptyBucketsAndCombineStatuses() {
        var em = mock(EntityManager.class);
        when(em.find(Application.class, 7L)).thenReturn(mock(Application.class));
        TypedQuery<Object[]> query = mock(TypedQuery.class, RETURNS_SELF);
        when(em.createQuery(anyString(), eq(Object[].class))).thenReturn(query);
        when(query.getResultList()).thenReturn(List.of(
                new Object[]{AnomalySeverity.HIGH, AnomalyStatus.OPEN, 2L},
                new Object[]{AnomalySeverity.HIGH, AnomalyStatus.RESOLVED, 1L}));
        var counts = new AnomalyWorkflow(em, mock(UserRepository.class), mock(FindingAudit.class)).summary(7);
        assertEquals(3L, counts.total());
        assertEquals(3L, counts.bySeverity().get(AnomalySeverity.HIGH));
        assertEquals(0L, counts.bySeverity().get(AnomalySeverity.LOW));
        assertEquals(2L, counts.byStatus().get(AnomalyStatus.OPEN));
        verify(query).setParameter("applicationId", 7L);
    }

    @Test
    void severityIsValidatedAndReviewerAccessRequired() {
        var workflow = mock(AnomalyWorkflow.class);
        var controller = new AnomalyController(null, workflow, null);
        var officer = new TestingAuthenticationToken("staff", "", "ROLE_OFFICER");
        controller.list(7, "high", officer);
        verify(workflow).list(7, AnomalySeverity.HIGH);
        var error = assertThrows(IllegalArgumentException.class, () -> controller.list(7, "unknown", officer));
        assertEquals("Choose LOW, MEDIUM or HIGH severity.", error.getMessage());
        verifyNoMoreInteractions(workflow);
        assertThrows(AccessDeniedException.class, () -> controller.summary(7,
                new TestingAuthenticationToken("user", "", "ROLE_INSTITUTION")));
    }

    @Test
    void decisionAuditOmitsPrivateNotes() {
        var logs = mock(AuditService.class);
        var actor = new TestingAuthenticationToken("staff", "", "ROLE_OFFICER");
        var review = new AnomalyReview();
        review.setAnomaly(new Anomaly());
        review.setPreviousStatus(AnomalyStatus.CONFIRMED);
        review.setNewStatus(AnomalyStatus.RESOLVED);
        review.setReason("private comment");
        new FindingAudit(logs).reviewed(7, review, actor);
        verify(logs).log(eq(7L), eq(AuditAction.ANOMALY_REVIEWED),
                argThat(message -> message.contains("CONFIRMED to RESOLVED") && !message.contains("private")), eq(actor));
    }
}
