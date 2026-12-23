package com.aicte.smartverify.anomaly.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
@Table(name = "ai_analysis", indexes = @Index(columnList = "document_version_id, created_at"))
public class AiAnalysis extends AuditedEntity {
    public enum Status { PENDING, SUCCEEDED, FAILED }

    @Column(nullable = false)
    private Long documentVersionId;
    @Column(nullable = false, length = 128)
    private String modelName;
    @Column(nullable = false, length = 32)
    private String promptVersion;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Status runStatus = Status.PENDING;
    @Column(columnDefinition = "json")
    private String resultJson;
    @Column(length = 64)
    private String errorCode;
}
