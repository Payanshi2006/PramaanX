package com.aicte.smartverify.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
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
public class ApplicationRequest {

    @NotBlank(message = "Application title is required")
    @Size(max = 160, message = "Application title must not exceed 160 characters")
    private String title;

    @NotNull(message = "Institution is required")
    private Long institutionId;

    @NotBlank(message = "Academic year is required")
    @Pattern(regexp = "^\\d{4}-\\d{4}$", message = "Academic year must use YYYY-YYYY format, e.g. 2026-2027")
    private String academicYear;

    @Size(max = 1000, message = "Description must not exceed 1000 characters")
    private String description;
}
