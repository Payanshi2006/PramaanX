package com.aicte.smartverify.verification.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Request body for {@code POST /api/verification/{documentId}}. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VerificationRequest {

    @NotNull(message = "applicationId is required")
    @Positive(message = "applicationId must be positive")
    private Long applicationId;

    @Size(max = 255)
    private String fileName;

    @Size(max = 120)
    private String contentType;

    @Size(max = 150)
    private String referenceNumber;

    /** Optional Base64-encoded PDF/PNG/JPG bytes. */
    private String fileContentBase64;

    /** Optional raw QR text for quick API smoke tests. */
    @Size(max = 2048)
    private String qrPayloadOverride;

    private Long checkedByUserId;
}
