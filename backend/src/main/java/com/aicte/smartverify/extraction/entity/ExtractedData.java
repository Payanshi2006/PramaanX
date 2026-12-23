package com.aicte.smartverify.extraction.entity;

import com.aicte.smartverify.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "extracted_data", indexes = {
        @Index(name = "idx_ext_document", columnList = "document_id, created_at")
})
public class ExtractedData extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "document_id", nullable = false)
    private Long documentId;

    @Column(name = "document_version_id")
    private Long documentVersionId;

    @Enumerated(EnumType.STRING)
    @Column(name = "extraction_method", nullable = false, length = 24)
    private ExtractionMethod extractionMethod;

    @Enumerated(EnumType.STRING)
    @Column(name = "extraction_status", nullable = false, length = 24)
    private ExtractionStatus extractionStatus;

    @Column(name = "page_count")
    private Integer pageCount;

    @Column(name = "raw_text", columnDefinition = "LONGTEXT")
    private String rawText;

    @Column(name = "readable", nullable = false)
    private boolean readable;

    @Column(name = "error_message", length = 500)
    private String errorMessage;

    @Column(name = "extracted_at")
    private Instant extractedAt;
}
