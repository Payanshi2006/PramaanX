package com.aicte.smartverify.audit.dto;

import com.aicte.smartverify.audit.entity.*;
import java.time.Instant;

public record AuditEntry(Long id, Long applicationId, Long actorUserId, String actorName,
                         AuditAction action, String summary, Instant createdAt) {
    public static AuditEntry from(AuditLog row) {
        return new AuditEntry(row.getId(), row.getApplicationId(), row.getActorUserId(), row.getActorName(), row.getAction(), row.getSummary(), row.getCreatedAt());
    }
}
