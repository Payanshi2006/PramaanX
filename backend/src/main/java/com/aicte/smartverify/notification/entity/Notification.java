package com.aicte.smartverify.notification.entity;

import com.aicte.smartverify.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Table(name = "notifications", indexes = {
    @Index(name = "idx_notification_recipient_time", columnList = "recipient_id,created_at,id"),
    @Index(name = "idx_notification_unread", columnList = "recipient_id,read_at")
})
@Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
public class Notification extends BaseEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "recipient_id", nullable = false, updatable = false)
    private Long recipientId;
    @Column(name = "application_id", nullable = false, updatable = false)
    private Long applicationId;
    @Column(nullable = false, updatable = false, length = 120)
    private String title;
    @Column(nullable = false, updatable = false, length = 500)
    private String message;
    @Column(name = "read_at")
    private Instant readAt;
}
