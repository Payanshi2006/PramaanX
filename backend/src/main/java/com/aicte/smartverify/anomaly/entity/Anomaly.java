package com.aicte.smartverify.anomaly.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
@Table(name = "anomalies", indexes = @Index(columnList = "status, severity, created_at"))
public class Anomaly extends AuditedEntity {
    @ManyToOne(fetch = FetchType.LAZY)
    private AiAnalysis analysis;
    @ManyToOne(fetch = FetchType.LAZY)
    private DocumentComparison comparison;
    @Column(nullable = false, length = 32)
    private String anomalyType;
    @Column(length = 64)
    private String fieldName;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private AnomalySeverity severity;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private AnomalyStatus status = AnomalyStatus.OPEN;
    @Column(nullable = false, columnDefinition = "json")
    private String evidence;

    public static Anomaly exactDuplicate(DocumentComparison comparison) {
        Anomaly issue = new Anomaly();
        issue.comparison = comparison;
        issue.anomalyType = "EXACT_DUPLICATE";
        issue.severity = AnomalySeverity.HIGH;
        issue.evidence = "{\"method\":\"SHA256\",\"bytesVerified\":true}";
        return issue;
    }
}
