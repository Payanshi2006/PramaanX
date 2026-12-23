package com.aicte.smartverify.compliance.service;

import com.aicte.smartverify.compliance.dto.ComplianceRuleRequest;
import com.aicte.smartverify.compliance.entity.RuleType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ComplianceRuleValidatorTest {

    private final ComplianceRuleValidator validator = new ComplianceRuleValidator();

    private static ComplianceRuleRequest.ComplianceRuleRequestBuilder validRequest() {
        return ComplianceRuleRequest.builder()
                .ruleCode("EOA-DOC-01")
                .description("Affidavit / undertaking is uploaded")
                .applicationCategory("EOA")
                .ruleType(RuleType.REQUIRED_DOCUMENT)
                .requiredDocumentType("AFFIDAVIT");
    }

    // ---------- valid input ----------

    @Test
    void validRequestHasNoErrors() {
        assertThat(validator.validate(validRequest().build())).isEmpty();
    }

    @Test
    void lowerCaseRuleCodeIsAcceptedBecauseItIsNormalised() {
        assertThat(validator.validate(validRequest().ruleCode("eoa-doc-01").build())).isEmpty();
    }

    @Test
    void ruleCodeWithSurroundingSpacesIsAccepted() {
        assertThat(validator.validate(validRequest().ruleCode("  EOA-EXP-01  ").build())).isEmpty();
    }

    @Test
    void threeDigitRuleNumberIsAccepted() {
        assertThat(validator.validate(validRequest().ruleCode("EOA-DOC-101").build())).isEmpty();
    }

    @Test
    void expiryRuleDoesNotNeedADocumentType() {
        ComplianceRuleRequest request = validRequest()
                .ruleCode("EOA-EXP-01")
                .ruleType(RuleType.EXPIRY_CHECK)
                .requiredDocumentType(null)
                .build();
        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void manualRuleDoesNotNeedADocumentType() {
        ComplianceRuleRequest request = validRequest()
                .ruleCode("EOA-INF-01")
                .ruleType(RuleType.MANUAL_CHECK)
                .requiredDocumentType("   ")
                .build();
        assertThat(validator.validate(request)).isEmpty();
    }

    @Test
    void categoryWithSpacesIsAcceptedAsUnderscores() {
        assertThat(validator.validate(validRequest().applicationCategory("new institution").build())).isEmpty();
    }

    // ---------- rule code ----------

    @ParameterizedTest
    @ValueSource(strings = {"EOA", "EOA-DOC", "EOA_DOC_01", "EOA-DOC-1", "-DOC-01", "EOA-DOC-01-EXTRA", "EOA DOC 01", "E-D-01"})
    void malformedRuleCodeIsRejected(String code) {
        List<String> errors = validator.validate(validRequest().ruleCode(code).build());
        assertThat(errors).hasSize(1);
        assertThat(errors.get(0)).startsWith("Rule code must look like");
    }

    @Test
    void blankRuleCodeIsRejected() {
        List<String> errors = validator.validate(validRequest().ruleCode("   ").build());
        assertThat(errors).containsExactly("Rule code is required");
    }

    @Test
    void nullRuleCodeIsRejected() {
        List<String> errors = validator.validate(validRequest().ruleCode(null).build());
        assertThat(errors).containsExactly("Rule code is required");
    }

    // ---------- description ----------

    @Test
    void shortDescriptionIsRejected() {
        List<String> errors = validator.validate(validRequest().description("too short").build());
        assertThat(errors).containsExactly("Description must be at least 10 characters");
    }

    @Test
    void descriptionOfExactlyMinimumLengthIsAccepted() {
        assertThat(validator.validate(validRequest().description("1234567890").build())).isEmpty();
    }

    @Test
    void descriptionLongerThanLimitIsRejected() {
        String tooLong = "x".repeat(ComplianceRuleValidator.MAX_DESCRIPTION_LENGTH + 1);
        List<String> errors = validator.validate(validRequest().description(tooLong).build());
        assertThat(errors).containsExactly("Description must be at most 500 characters");
    }

    @Test
    void descriptionOfExactlyMaximumLengthIsAccepted() {
        String atLimit = "x".repeat(ComplianceRuleValidator.MAX_DESCRIPTION_LENGTH);
        assertThat(validator.validate(validRequest().description(atLimit).build())).isEmpty();
    }

    @Test
    void missingDescriptionIsRejected() {
        List<String> errors = validator.validate(validRequest().description(null).build());
        assertThat(errors).containsExactly("Description is required");
    }

    // ---------- category ----------

    @ParameterizedTest
    @ValueSource(strings = {"EOA!", "1EOA", "E", "EOA-X"})
    void invalidCategoryIsRejected(String category) {
        List<String> errors = validator.validate(validRequest().applicationCategory(category).build());
        assertThat(errors).hasSize(1);
        assertThat(errors.get(0)).startsWith("Application category must use");
    }

    @Test
    void missingCategoryIsRejected() {
        List<String> errors = validator.validate(validRequest().applicationCategory("  ").build());
        assertThat(errors).containsExactly("Application category is required");
    }

    // ---------- rule type and document type ----------

    @Test
    void missingRuleTypeIsRejected() {
        List<String> errors = validator.validate(validRequest().ruleType(null).build());
        assertThat(errors).containsExactly("Rule type is required");
    }

    @Test
    void requiredDocumentRuleMustNameTheDocumentType() {
        List<String> errors = validator.validate(validRequest().requiredDocumentType(null).build());
        assertThat(errors).containsExactly("A required-document rule must name the document type");
    }

    @Test
    void invalidDocumentTypeIsRejected() {
        List<String> errors = validator.validate(validRequest().requiredDocumentType("noc!!").build());
        assertThat(errors).containsExactly("Document type must use letters, digits and underscores (for example NOC)");
    }

    // ---------- combined behaviour ----------

    @Test
    void everyProblemIsReportedAtOnce() {
        ComplianceRuleRequest request = validRequest()
                .ruleCode("bad")
                .description("short")
                .ruleType(null)
                .build();
        assertThat(validator.validate(request)).hasSize(3);
    }

    @Test
    void nullRequestIsRejected() {
        assertThat(validator.validate(null)).containsExactly("Request body is required");
    }

    @Test
    void validateOrThrowJoinsAllMessages() {
        ComplianceRuleRequest request = validRequest().ruleCode("bad").description("short").build();
        assertThatThrownBy(() -> validator.validateOrThrow(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Rule code must look like")
                .hasMessageContaining("Description must be at least 10 characters");
    }

    @Test
    void validateOrThrowAcceptsValidRequest() {
        assertThatCode(() -> validator.validateOrThrow(validRequest().build())).doesNotThrowAnyException();
    }

    // ---------- normalisation helpers ----------

    @Test
    void normalizeCodeTrimsAndUpperCases() {
        assertThat(validator.normalizeCode("  eoa-doc-01 ")).isEqualTo("EOA-DOC-01");
    }

    @Test
    void normalizeCodeKeepsNull() {
        assertThat(validator.normalizeCode(null)).isNull();
    }

    @Test
    void normalizeTokenTurnsSpacesIntoUnderscores() {
        assertThat(validator.normalizeToken(" new   institution ")).isEqualTo("NEW_INSTITUTION");
    }

    @Test
    void normalizeTokenTurnsBlankIntoNull() {
        assertThat(validator.normalizeToken("   ")).isNull();
        assertThat(validator.normalizeToken(null)).isNull();
    }
}
