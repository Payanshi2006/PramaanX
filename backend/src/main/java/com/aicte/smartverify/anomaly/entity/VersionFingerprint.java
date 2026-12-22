package com.aicte.smartverify.anomaly.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
@Table(name = "version_fingerprints", indexes = @Index(columnList = "institution_id, digest, byte_count"))
public class VersionFingerprint extends AuditedEntity {
    @Column(nullable = false, unique = true)
    private Long versionId;
    @Column(nullable = false)
    private Long institutionId;
    @Column(nullable = false)
    private Long applicationId;
    @Column(nullable = false, columnDefinition = "binary(32)")
    private byte[] digest;
    @Column(nullable = false)
    private long byteCount;
    @Column(nullable = false, length = 1024)
    private String storagePath;
}
