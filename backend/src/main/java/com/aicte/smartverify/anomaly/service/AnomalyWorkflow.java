package com.aicte.smartverify.anomaly.service;

import com.aicte.smartverify.anomaly.entity.*;
import com.aicte.smartverify.application.entity.Application;
import com.aicte.smartverify.common.exception.ResourceNotFoundException;
import com.aicte.smartverify.auth.repository.UserRepository;
import jakarta.persistence.*;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AnomalyWorkflow {
    private final EntityManager em;

    public record Item(Long id, String field, String type, AnomalySeverity severity,
                       AnomalyStatus status, String evidence, boolean advisory) {
        static Item from(Anomaly row) {
            return new Item(row.getId(), row.getFieldName(), row.getAnomalyType(), row.getSeverity(),
                    row.getStatus(), row.getEvidence(), row.getAnalysis() != null);
        }
    }

    @Transactional(readOnly = true)
    public List<Item> list(long applicationId) {
        if (em.find(Application.class, applicationId) == null)
            throw new ResourceNotFoundException("Application not found");
        return em.createQuery("""
                select a from Anomaly a
                left join a.comparison c left join a.analysis ai
                where exists (select v.id from DocumentVersion v
                    where v.document.applicationId = :applicationId
                    and (v.id = c.leftVersionId or v.id = c.rightVersionId or v.id = ai.documentVersionId))
                order by a.createdAt desc, a.id desc
                """, Anomaly.class)
                .setParameter("applicationId", applicationId)
                .getResultList().stream().map(Item::from).toList();
    }

    private final UserRepository users;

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
    public Item review(long id, Decision decision, String email) {
        if (decision == null || decision.reason() == null || decision.reason().isBlank()
                || decision.reason().length() > 1000)
            throw new IllegalArgumentException("Enter a review reason of up to 1000 characters");
        var row = em.find(Anomaly.class, id, LockModeType.PESSIMISTIC_WRITE);
        if (row == null) throw new ResourceNotFoundException("Anomaly not found");
        if (!allowed(row.getStatus(), decision.status()))
            throw new IllegalArgumentException("Invalid review transition");
        var user = users.findByEmail(email).orElseThrow(() -> new ResourceNotFoundException("Reviewer not found"));
        var audit = new AnomalyReview();
        audit.setAnomaly(row);
        audit.setReviewerId(user.getId());
        audit.setPreviousStatus(row.getStatus());
        audit.setNewStatus(decision.status());
        audit.setReason(decision.reason().strip());
        em.persist(audit);
        row.setStatus(decision.status());
        return Item.from(row);
    }
}
