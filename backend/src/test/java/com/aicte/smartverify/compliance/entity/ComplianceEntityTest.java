package com.aicte.smartverify.compliance.entity;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ComplianceEntityTest {

    private static ComplianceRule rule() {
        return ComplianceRule.builder()
                .ruleCode("EOA-DOC-01")
                .description("Affidavit / undertaking is uploaded")
                .applicationCategory("EOA")
                .ruleType(RuleType.REQUIRED_DOCUMENT)
                .requiredDocumentType("AFFIDAVIT")
                .build();
    }

    private static ComplianceResult resultWith(ComplianceStatus status) {
        ComplianceResult result = ComplianceResult.builder().applicationId(1L).rule(rule()).build();
        result.setStatus(status);
        return result;
    }

    // ---------- RuleType ----------

    @Test
    void onlyRequiredDocumentRulesNeedADocumentType() {
        assertThat(RuleType.REQUIRED_DOCUMENT.requiresDocumentType()).isTrue();
        assertThat(RuleType.EXPIRY_CHECK.requiresDocumentType()).isFalse();
        assertThat(RuleType.MANUAL_CHECK.requiresDocumentType()).isFalse();
    }

    @Test
    void onlyManualChecksAreAlwaysManual() {
        assertThat(RuleType.MANUAL_CHECK.isAlwaysManual()).isTrue();
        assertThat(RuleType.REQUIRED_DOCUMENT.isAlwaysManual()).isFalse();
        assertThat(RuleType.EXPIRY_CHECK.isAlwaysManual()).isFalse();
    }

    // ---------- ComplianceRule ----------

    @Test
    void newRuleIsMandatoryAndActiveByDefault() {
        ComplianceRule rule = rule();

        assertThat(rule.isMandatory()).isTrue();
        assertThat(rule.isActive()).isTrue();
    }

    @Test
    void noArgsConstructorAlsoUsesTheDefaults() {
        ComplianceRule rule = new ComplianceRule();

        assertThat(rule.isMandatory()).isTrue();
        assertThat(rule.isActive()).isTrue();
    }

    @Test
    void ruleAppliesToItsCategoryIgnoringCase() {
        assertThat(rule().appliesTo("eoa")).isTrue();
        assertThat(rule().appliesTo("  EOA ")).isTrue();
    }

    @Test
    void ruleDoesNotApplyToOtherCategories() {
        assertThat(rule().appliesTo("CLOSURE")).isFalse();
        assertThat(rule().appliesTo(null)).isFalse();
    }

    @Test
    void deactivateSwitchesTheRuleOffAndCanBeRepeated() {
        ComplianceRule rule = rule();

        rule.deactivate();
        rule.deactivate();

        assertThat(rule.isActive()).isFalse();
    }

    // ---------- ComplianceResult ----------

    @Test
    void newResultStartsAsPending() {
        ComplianceResult result = ComplianceResult.builder().applicationId(1L).rule(rule()).build();

        assertThat(result.getStatus()).isEqualTo(ComplianceStatus.PENDING);
        assertThat(result.getEvaluatedAt()).isNull();
        assertThat(result.isPassing()).isFalse();
        assertThat(result.needsAttention()).isFalse();
    }

    @Test
    void recordOutcomeStoresStatusReasonEvidenceAndTime() {
        ComplianceResult result = resultWith(ComplianceStatus.PENDING);

        result.recordOutcome(ComplianceStatus.COMPLIANT, "Affidavit found", 42L);

        assertThat(result.getStatus()).isEqualTo(ComplianceStatus.COMPLIANT);
        assertThat(result.getReason()).isEqualTo("Affidavit found");
        assertThat(result.getDocumentId()).isEqualTo(42L);
        assertThat(result.getEvaluatedAt()).isNotNull();
    }

    @Test
    void missingDocumentIsRecordedWithoutEvidence() {
        ComplianceResult result = resultWith(ComplianceStatus.PENDING);

        result.recordOutcome(ComplianceStatus.NON_COMPLIANT, "No affidavit uploaded", null);

        assertThat(result.getDocumentId()).isNull();
        assertThat(result.needsAttention()).isTrue();
    }

    @Test
    void recordOutcomeRejectsNull() {
        ComplianceResult result = resultWith(ComplianceStatus.PENDING);

        assertThatThrownBy(() -> result.recordOutcome(null, "reason", 1L))
                .isInstanceOf(NullPointerException.class);
    }

    @ParameterizedTest
    @EnumSource(value = ComplianceStatus.class, names = {"COMPLIANT", "NOT_APPLICABLE"})
    void metOrNotApplicableRulesPass(ComplianceStatus status) {
        ComplianceResult result = resultWith(status);

        assertThat(result.isPassing()).isTrue();
        assertThat(result.needsAttention()).isFalse();
    }

    @ParameterizedTest
    @EnumSource(value = ComplianceStatus.class, names = {"NON_COMPLIANT", "MANUAL_REVIEW_REQUIRED"})
    void failedOrUnclearRulesNeedAttention(ComplianceStatus status) {
        ComplianceResult result = resultWith(status);

        assertThat(result.needsAttention()).isTrue();
        assertThat(result.isPassing()).isFalse();
    }
}
