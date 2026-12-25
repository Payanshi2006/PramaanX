package com.aicte.smartverify.compliance.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record EvaluationRequest(
        @NotBlank String category,
        @NotNull List<@Valid @NotNull DocumentSnapshot> documents) {
}
