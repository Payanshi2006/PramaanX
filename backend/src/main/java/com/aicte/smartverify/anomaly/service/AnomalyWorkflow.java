package com.aicte.smartverify.anomaly.service;

import com.aicte.smartverify.anomaly.entity.*;
import com.aicte.smartverify.application.entity.Application;
import com.aicte.smartverify.auth.repository.UserRepository;
import com.aicte.smartverify.common.exception.ResourceNotFoundException;
import com.aicte.smartverify.document.entity.DocumentVersion;
import jakarta.persistence.*;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AnomalyWorkflow {
    private final EntityManager em;
    private final UserRepository users;
    private final FindingAudit timeline;

    public record EvidenceDoc(long documentId, long versionId, int versionNumber) {}

    public record Item(Long id, String field, String type, AnomalySeverity severity,
                       AnomalyStatus status, String evidence, boolean advisory, List<EvidenceDoc> documents) {}

    private List<Long> sourceIds(Anomaly row) {
        var pair = row.getComparison();
        if (pair == null && row.getAnalysis() != null) {
            pair = em.createQuery("select c from DocumentComparison c where c.advisoryAnalysis = :analysis",
                    DocumentComparison.class).setParameter("analysis", row.getAnalysis())
                    .getResultList().stream().findFirst().orElse(null);
            if (pair == null) return List.of(row.getAnalysis().getDocumentVersionId());
        }
        return pair == null ? List.of() : List.of(pair.getLeftVersionId(), pair.getRightVersionId());
    }

    private Item item(Anomaly row) {
        var docs = sourceIds(row).stream().map(id -> em.find(DocumentVersion.class, id))
                .filter(java.util.Objects::nonNull)
                .map(v -> new EvidenceDoc(v.getDocument().getId(), v.getId(), v.getVersionNumber())).toList();
        return new Item(row.getId(), row.getFieldName(), row.getAnomalyType(), row.getSeverity(),
                row.getStatus(), row.getEvidence(), row.getAnalysis() != null, docs);
    }

    @Transactional(readOnly = true)
    public DocumentVersion evidence(long id, long documentId, long versionId) {
        var row = em.find(Anomaly.class, id);
        if (row != null && sourceIds(row).contains(versionId)) {
            var version = em.find(DocumentVersion.class, versionId);
            if (version != null && version.getDocument().getId().equals(documentId)) return version;
        }
        throw new ResourceNotFoundException("Evidence document not found");
    }

    private static final String SCOPE = """
             from Anomaly a
             left join a.comparison c left join a.analysis ai
             where exists (select v.id from DocumentVersion v
                 where v.document.applicationId = :applicationId
                 and (v.id = c.leftVersionId or v.id = c.rightVersionId or v.id = ai.documentVersionId))
            """;

    public record Counts(long total, Map<AnomalySeverity, Long> bySeverity, Map<AnomalyStatus, Long> byStatus) {}

    private void requireApplication(long applicationId) {
        if (em.find(Application.class, applicationId) == null)
            throw new ResourceNotFoundException("Application not found");
    }

    @Transactional(readOnly = true)
    public Counts summary(long applicationId) {
        requireApplication(applicationId);
        var groups = em.createQuery("select a.severity, a.status, count(a)" + SCOPE
                        + " group by a.severity, a.status", Object[].class)
                .setParameter("applicationId", applicationId).getResultList();
        var severity = new EnumMap<AnomalySeverity, Long>(AnomalySeverity.class);
        var status = new EnumMap<AnomalyStatus, Long>(AnomalyStatus.class);
        for (var key : AnomalySeverity.values()) severity.put(key, 0L);
        for (var key : AnomalyStatus.values()) status.put(key, 0L);
        long total = 0;
        for (var group : groups) {
            long count = (Long) group[2];
            severity.merge((AnomalySeverity) group[0], count, Long::sum);
            status.merge((AnomalyStatus) group[1], count, Long::sum);
            total += count;
        }
        return new Counts(total, severity, status);
    }

    @Transactional(readOnly = true)
    public List<Item> list(long applicationId, AnomalySeverity severity) {
        requireApplication(applicationId);
        return em.createQuery("select a" + SCOPE + " and (:severity is null or a.severity = :severity)" + " order by a.createdAt desc, a.id desc", Anomaly.class)
                .setParameter("applicationId", applicationId)
                .setParameter("severity", severity)
                .getResultList().stream().map(this::item).toList();
    }

    public record Decision(AnomalyStatus status, String reason) {}

    static boolean allowed(AnomalyStatus from, AnomalyStatus to) {
        return switch (from) {
            case OPEN -> to == AnomalyStatus.IN_REVIEW;
            case IN_REVIEW -> to == AnomalyStatus.CONFIRMED || to == AnomalyStatus.DISMISSED;
            case CONFIRMED -> to == AnomalyStatus.RESOLVED;
            default -> false;
        };
    }

    @Transactional
    public Item review(long id, Decision decision, Authentication actor) {
        if (decision == null || decision.reason() == null || decision.reason().isBlank()
                || decision.reason().length() > 1000)
            throw new IllegalArgumentException("Enter a review reason of up to 1000 characters");
        var row = em.find(Anomaly.class, id, LockModeType.PESSIMISTIC_WRITE);
        if (row == null) throw new ResourceNotFoundException("Anomaly not found");
        if (!allowed(row.getStatus(), decision.status()))
            throw new IllegalArgumentException("This decision is unavailable for the current status. Refresh the findings and try again.");
        var user = users.findByEmail(actor.getName()).orElseThrow(() -> new ResourceNotFoundException("Reviewer not found"));
        var audit = new AnomalyReview();
        audit.setAnomaly(row);
        audit.setReviewerId(user.getId());
        audit.setPreviousStatus(row.getStatus());
        audit.setNewStatus(decision.status());
        audit.setReason(decision.reason().strip());
        em.persist(audit);
        row.setStatus(decision.status());
        var applications = em.createQuery("""
                select distinct v.document.applicationId from DocumentVersion v where v.id in :ids
                """, Long.class).setParameter("ids", sourceIds(row)).getResultList();
        if (applications.isEmpty()) throw new ResourceNotFoundException("Missing source application");
        applications.forEach(app -> timeline.reviewed(app, audit, actor));
        return item(row);
    }
}
