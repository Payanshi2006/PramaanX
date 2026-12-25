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
import java.time.LocalDate;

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

    @Column(name = "original_raw_text", columnDefinition = "LONGTEXT")
    private String originalRawText;

    @Column(name = "institution_name", length = 180)
    private String institutionName;

    @Column(name = "certificate_number", length = 64)
    private String certificateNumber;

    @Column(name = "issue_date")
    private LocalDate issueDate;

    @Column(name = "expiry_date")
    private LocalDate expiryDate;

    @Column(name = "address", length = 300)
    private String address;

    @Column(name = "confidence_score")
    private Double confidenceScore;

    @Column(name = "low_confidence", nullable = false)
    private boolean lowConfidence;

    @Column(name = "manually_edited", nullable = false)
    private boolean manuallyEdited;

    @Column(name = "edited_by", length = 120)
    private String editedBy;

    @Column(name = "edited_at")
    private Instant editedAt;

    @Column(name = "unreadable_reason", length = 500)
    private String unreadableReason;

    @Column(name = "readable", nullable = false)
    private boolean readable;

    @Column(name = "error_message", length = 500)
    private String errorMessage;

    @Column(name = "extracted_at")
    private Instant extractedAt;
}
