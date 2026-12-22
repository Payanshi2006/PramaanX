package com.aicte.smartverify.compliance.dto;

import com.aicte.smartverify.compliance.entity.RuleType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Body of {@code POST /api/compliance/rules} and {@code PUT /api/compliance/rules/{id}}.
 *
 * <p>Annotations here catch missing and oversized fields. Format and cross-field checks
 * (rule code pattern, document type for required-document rules) are done by
 * {@code ComplianceRuleValidator}.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ComplianceRuleRequest {

    @NotBlank(message = "Rule code is required")
    @Size(max = 50, message = "Rule code must be at most 50 characters")
    private String ruleCode;

    @NotBlank(message = "Description is required")
    @Size(max = 500, message = "Description must be at most 500 characters")
    private String description;

    @NotBlank(message = "Application category is required")
    @Size(max = 50, message = "Application category must be at most 50 characters")
    private String applicationCategory;

    @NotNull(message = "Rule type is required")
    private RuleType ruleType;

    @Size(max = 50, message = "Required document type must be at most 50 characters")
    private String requiredDocumentType;

    /** Optional. Defaults to true on create and is left unchanged on update when omitted. */
    private Boolean mandatory;

    /** Optional. Defaults to true on create and is left unchanged on update when omitted. */
    private Boolean active;
}
