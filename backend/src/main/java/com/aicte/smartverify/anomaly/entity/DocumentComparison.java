package com.aicte.smartverify.anomaly.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
@Table(name = "document_comparisons", uniqueConstraints = @UniqueConstraint(name = "uq_pair",
        columnNames = {"left_version_id", "right_version_id", "method", "rule_version"}))
public class DocumentComparison extends AuditedEntity {
    public enum Method { SHA256, FIELDS }
    public enum Outcome { MATCH, DIFFERENT, INCONCLUSIVE }

    @Column(nullable = false)
    private Long leftVersionId;
    @Column(nullable = false)
    private Long rightVersionId;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Method method;
    @Column(nullable = false, length = 32)
    private String ruleVersion;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Outcome outcome;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "advisory_analysis_id")
    private AiAnalysis advisoryAnalysis;
}
