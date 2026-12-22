package com.aicte.smartverify.anomaly.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
@Table(name = "anomaly_reviews")
public class AnomalyReview extends AuditedEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Anomaly anomaly;
    @Column(nullable = false)
    private Long reviewerId;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private AnomalyStatus previousStatus;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private AnomalyStatus newStatus;
    @Column(nullable = false, length = 1000)
    private String reason;
}
