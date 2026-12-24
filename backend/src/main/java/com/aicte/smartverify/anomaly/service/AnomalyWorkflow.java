package com.aicte.smartverify.anomaly.service;

import com.aicte.smartverify.anomaly.entity.*;
import com.aicte.smartverify.application.entity.Application;
import com.aicte.smartverify.common.exception.ResourceNotFoundException;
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
                       AnomalyStatus status, String evidence) {
        static Item from(Anomaly row) {
            return new Item(row.getId(), row.getFieldName(), row.getAnomalyType(), row.getSeverity(),
                    row.getStatus(), row.getEvidence());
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
}
