package com.aicte.smartverify.document.dto;

import com.aicte.smartverify.document.entity.Document;
import com.aicte.smartverify.document.entity.DocumentStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.HexFormat;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DocumentResponseDto {

    private Long id;
    private Long applicationId;
    private String documentTypeCode;
    private String originalFilename;
    private String mimeType;
    private Long fileSizeBytes;
    private String sha256Hash;
    private DocumentStatus status;
    private Integer currentVersion;
    private Instant createdAt;

    public static DocumentResponseDto fromEntity(Document document) {
        String hexDigest = document.getSha256Digest() != null && document.getSha256Digest().length > 0
                ? HexFormat.of().formatHex(document.getSha256Digest())
                : null;
        return DocumentResponseDto.builder()
                .id(document.getId())
                .applicationId(document.getApplicationId())
                .documentTypeCode(document.getDocumentType() != null ? document.getDocumentType().getCode() : null)
                .originalFilename(document.getOriginalFilename())
                .mimeType(document.getMimeType())
                .fileSizeBytes(document.getFileSizeBytes())
                .sha256Hash(hexDigest)
                .status(document.getStatus())
                .currentVersion(document.getCurrentVersion())
                .createdAt(document.getCreatedAt())
                .build();
    }
}
