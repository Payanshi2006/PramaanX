package com.aicte.smartverify.compliance.dto;

import com.aicte.smartverify.compliance.entity.ComplianceRule;
import com.aicte.smartverify.compliance.entity.RuleType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** A compliance rule as returned by the API. */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ComplianceRuleResponse {

    private Long id;
    private String ruleCode;
    private String description;
    private String applicationCategory;
    private RuleType ruleType;
    private String requiredDocumentType;
    private boolean mandatory;
    private boolean active;
    private Instant createdAt;
    private Instant updatedAt;

    public static ComplianceRuleResponse from(ComplianceRule rule) {
        return ComplianceRuleResponse.builder()
                .id(rule.getId())
                .ruleCode(rule.getRuleCode())
                .description(rule.getDescription())
                .applicationCategory(rule.getApplicationCategory())
                .ruleType(rule.getRuleType())
                .requiredDocumentType(rule.getRequiredDocumentType())
                .mandatory(rule.isMandatory())
                .active(rule.isActive())
                .createdAt(rule.getCreatedAt())
                .updatedAt(rule.getUpdatedAt())
                .build();
    }
}
