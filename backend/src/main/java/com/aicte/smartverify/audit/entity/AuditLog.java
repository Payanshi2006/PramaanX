package com.aicte.smartverify.audit.entity;

import com.aicte.smartverify.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Immutable;

@Entity
@Table(name = "audit_logs", indexes = @Index(name = "idx_audit_application_time", columnList = "application_id,created_at,id"))
@Immutable
@Getter @Builder @NoArgsConstructor @AllArgsConstructor
public class AuditLog extends BaseEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "application_id", nullable = false, updatable = false)
    private Long applicationId;
    @Column(name = "actor_user_id", nullable = false, updatable = false)
    private Long actorUserId;
    @Column(name = "actor_name", nullable = false, updatable = false, length = 120)
    private String actorName;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 50)
    private AuditAction action;
    @Column(nullable = false, updatable = false, length = 500)
    private String summary;
}
