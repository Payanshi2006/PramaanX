package com.aicte.smartverify.application.dto;

import com.aicte.smartverify.application.entity.ApplicationStatus;
import jakarta.validation.constraints.NotNull;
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
public class ApplicationDecisionRequest {

    @NotNull(message = "Target status is required")
    private ApplicationStatus status;

    @Size(max = 1000, message = "Decision comment must not exceed 1000 characters")
    private String comment;
}
