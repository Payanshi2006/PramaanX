package com.aicte.smartverify.audit.entity;

import com.aicte.smartverify.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

@Entity
@Table(
        name = "auth_audit_logs",
        indexes = {
                @Index(name = "idx_auth_audit_user_time", columnList = "user_id,created_at"),
                @Index(name = "idx_auth_audit_email_time", columnList = "email,created_at")
        }
)
@Immutable
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthAuditLog extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", updatable = false)
    private Long userId;

    @Column(name = "email", nullable = false, updatable = false, length = 180)
    private String email;

    @Column(name = "role_name", updatable = false, length = 30)
    private String roleName;

    @Column(name = "event_type", nullable = false, updatable = false, length = 30)
    private String eventType;

    @Column(name = "details", updatable = false, length = 255)
    private String details;
}
