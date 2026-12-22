package com.aicte.smartverify.document.entity;

import com.aicte.smartverify.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "document_types")
public class DocumentType extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String code;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(length = 500)
    private String description;

    @Builder.Default
    @Column(name = "allowed_mime_types", nullable = false, length = 255)
    private String allowedMimeTypes = "application/pdf,image/jpeg,image/png";

    @Builder.Default
    @Column(name = "max_size_bytes", nullable = false)
    private Long maxSizeBytes = 10485760L;

    @Builder.Default
    @Column(name = "ocr_required", nullable = false)
    private boolean ocrRequired = false;

    @Builder.Default
    @Column(nullable = false)
    private boolean active = true;
}
