package com.aicte.smartverify.document.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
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
public class DocumentUploadDto {

    @NotNull(message = "applicationId is required")
    @Positive(message = "applicationId must be positive")
    private Long applicationId;

    @NotBlank(message = "documentTypeCode is required")
    private String documentTypeCode;

    @Positive(message = "institutionId must be positive")
    private Long institutionId;

    @Positive(message = "uploadedBy must be positive")
    private Long uploadedBy;
}
