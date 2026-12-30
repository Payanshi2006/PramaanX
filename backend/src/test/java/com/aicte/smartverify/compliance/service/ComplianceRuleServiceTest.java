package com.aicte.smartverify.compliance.service;

import com.aicte.smartverify.common.exception.ResourceNotFoundException;
import com.aicte.smartverify.compliance.dto.ComplianceRuleRequest;
import com.aicte.smartverify.compliance.dto.ComplianceRuleResponse;
import com.aicte.smartverify.compliance.entity.ComplianceRule;
import com.aicte.smartverify.compliance.entity.RuleType;
import com.aicte.smartverify.compliance.repository.ComplianceRuleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ComplianceRuleServiceTest {

    @Mock
    private ComplianceRuleRepository ruleRepository;

    private ComplianceRuleService service;

    @BeforeEach
    void setUp() {
        service = new ComplianceRuleService(ruleRepository, new ComplianceRuleValidator());
    }

    private static ComplianceRuleRequest.ComplianceRuleRequestBuilder validRequest() {
        return ComplianceRuleRequest.builder()
                .ruleCode("EOA-DOC-01")
                .description("Affidavit / undertaking is uploaded")
                .applicationCategory("EOA")
                .ruleType(RuleType.REQUIRED_DOCUMENT)
                .requiredDocumentType("AFFIDAVIT");
    }

    private static ComplianceRule existingRule(long id, String code) {
        return ComplianceRule.builder()
                .id(id)
                .ruleCode(code)
                .description("Existing rule description")
                .applicationCategory("EOA")
                .ruleType(RuleType.REQUIRED_DOCUMENT)
                .requiredDocumentType("NOC")
                .build();
    }

    private void saveReturnsArgument() {
        when(ruleRepository.save(any(ComplianceRule.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    // ---------- create ----------

    @Test
    void createSavesNormalisedRuleWithDefaults() {
        when(ruleRepository.existsByRuleCodeIgnoreCase("EOA-DOC-01")).thenReturn(false);
        when(ruleRepository.save(any(ComplianceRule.class))).thenAnswer(invocation -> {
            ComplianceRule rule = invocation.getArgument(0);
            rule.setId(1L);
            return rule;
        });

        ComplianceRuleResponse response = service.create(validRequest()
                .ruleCode(" eoa-doc-01 ")
                .applicationCategory("eoa")
                .requiredDocumentType("affidavit")
                .build());

        assertThat(response.getId()).isEqualTo(1L);
        assertThat(response.getRuleCode()).isEqualTo("EOA-DOC-01");
        assertThat(response.getApplicationCategory()).isEqualTo("EOA");
        assertThat(response.getRequiredDocumentType()).isEqualTo("AFFIDAVIT");
        assertThat(response.isMandatory()).isTrue();
        assertThat(response.isActive()).isTrue();
    }

    @Test
    void createHonoursExplicitFlags() {
        when(ruleRepository.existsByRuleCodeIgnoreCase("EOA-DOC-01")).thenReturn(false);
        saveReturnsArgument();

        ComplianceRuleResponse response = service.create(validRequest().mandatory(false).active(false).build());

        assertThat(response.isMandatory()).isFalse();
        assertThat(response.isActive()).isFalse();
    }

    @Test
    void createTrimsDescription() {
        when(ruleRepository.existsByRuleCodeIgnoreCase("EOA-DOC-01")).thenReturn(false);
        saveReturnsArgument();

        service.create(validRequest().description("   Affidavit is uploaded   ").build());

        ArgumentCaptor<ComplianceRule> captor = ArgumentCaptor.forClass(ComplianceRule.class);
        verify(ruleRepository).save(captor.capture());
        assertThat(captor.getValue().getDescription()).isEqualTo("Affidavit is uploaded");
    }

    @Test
    void createRejectsDuplicateCode() {
        when(ruleRepository.existsByRuleCodeIgnoreCase("EOA-DOC-01")).thenReturn(true);

        assertThatThrownBy(() -> service.create(validRequest().build()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("already exists")
                .hasMessageContaining("EOA-DOC-01");
        verify(ruleRepository, never()).save(any());
    }

    @Test
    void createRejectsDuplicateCodeRegardlessOfCaseOrWhitespace() {
        when(ruleRepository.existsByRuleCodeIgnoreCase("EOA-DOC-01")).thenReturn(true);

        assertThatThrownBy(() -> service.create(validRequest().ruleCode("  eoa-doc-01  ").build()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("EOA-DOC-01");
        verify(ruleRepository, never()).save(any());
    }

    @Test
    void createRejectsInvalidRequestWithoutTouchingTheRepository() {
        assertThatThrownBy(() -> service.create(validRequest().ruleCode("bad").build()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Rule code must look like");
        verifyNoInteractions(ruleRepository);
    }

    // ---------- read ----------

    @Test
    void getByIdReturnsTheRule() {
        when(ruleRepository.findById(5L)).thenReturn(Optional.of(existingRule(5L, "EOA-DOC-02")));

        ComplianceRuleResponse response = service.getById(5L);

        assertThat(response.getId()).isEqualTo(5L);
        assertThat(response.getRuleCode()).isEqualTo("EOA-DOC-02");
    }

    @Test
    void getByIdThrowsNotFoundForUnknownRule() {
        when(ruleRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Compliance rule not found with id: '99'");
    }

    @Test
    void listNormalisesTheCategoryFilter() {
        ComplianceRule rule = existingRule(1L, "NEW-EXP-01");
        when(ruleRepository.search("NEW_INSTITUTION", RuleType.EXPIRY_CHECK, true)).thenReturn(List.of(rule));

        List<ComplianceRuleResponse> result = service.list("new institution", RuleType.EXPIRY_CHECK, true);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getRuleCode()).isEqualTo("NEW-EXP-01");
    }

    @Test
    void listWithoutFiltersPassesNulls() {
        when(ruleRepository.search(isNull(), isNull(), isNull())).thenReturn(List.of());

        assertThat(service.list(null, null, null)).isEmpty();
    }

    @Test
    void listTreatsBlankCategoryAsNoFilter() {
        when(ruleRepository.search(isNull(), isNull(), isNull())).thenReturn(List.of());

        assertThat(service.list("   ", null, null)).isEmpty();
    }

    @Test
    void findActiveRulesUsesNormalisedCategory() {
        List<ComplianceRule> rules = List.of(existingRule(1L, "EOA-DOC-01"), existingRule(2L, "EOA-DOC-02"));
        when(ruleRepository.findByApplicationCategoryIgnoreCaseAndActiveTrueOrderByRuleCodeAsc("EOA")).thenReturn(rules);

        assertThat(service.findActiveRules(" eoa ")).hasSize(2);
    }

    @Test
    void findActiveRulesReturnsEmptyForBlankCategory() {
        assertThat(service.findActiveRules("  ")).isEmpty();
        verifyNoInteractions(ruleRepository);
    }

    // ---------- update ----------

    @Test
    void updateChangesTheFields() {
        ComplianceRule rule = existingRule(5L, "EOA-DOC-01");
        when(ruleRepository.findById(5L)).thenReturn(Optional.of(rule));
        when(ruleRepository.existsByRuleCodeIgnoreCaseAndIdNot("EOA-DOC-02", 5L)).thenReturn(false);
        saveReturnsArgument();

        ComplianceRuleResponse response = service.update(5L, validRequest()
                .ruleCode("EOA-DOC-02")
                .description("Updated rule description")
                .requiredDocumentType("NOC")
                .build());

        assertThat(response.getRuleCode()).isEqualTo("EOA-DOC-02");
        assertThat(response.getDescription()).isEqualTo("Updated rule description");
        assertThat(response.getRequiredDocumentType()).isEqualTo("NOC");
    }

    @Test
    void updateKeepsFlagsWhenTheyAreOmitted() {
        ComplianceRule rule = existingRule(5L, "EOA-DOC-01");
        rule.setMandatory(false);
        rule.setActive(false);
        when(ruleRepository.findById(5L)).thenReturn(Optional.of(rule));
        when(ruleRepository.existsByRuleCodeIgnoreCaseAndIdNot("EOA-DOC-01", 5L)).thenReturn(false);
        saveReturnsArgument();

        ComplianceRuleResponse response = service.update(5L, validRequest().mandatory(null).active(null).build());

        assertThat(response.isMandatory()).isFalse();
        assertThat(response.isActive()).isFalse();
    }

    @Test
    void updateRejectsACodeUsedByAnotherRule() {
        when(ruleRepository.findById(5L)).thenReturn(Optional.of(existingRule(5L, "EOA-DOC-01")));
        when(ruleRepository.existsByRuleCodeIgnoreCaseAndIdNot("EOA-DOC-09", 5L)).thenReturn(true);

        assertThatThrownBy(() -> service.update(5L, validRequest().ruleCode("EOA-DOC-09").build()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("already exists");
        verify(ruleRepository, never()).save(any());
    }

    @Test
    void updateRejectsLowercaseCollisionWithAnotherRule() {
        when(ruleRepository.findById(5L)).thenReturn(Optional.of(existingRule(5L, "EOA-DOC-01")));
        when(ruleRepository.existsByRuleCodeIgnoreCaseAndIdNot("EOA-DOC-09", 5L)).thenReturn(true);

        assertThatThrownBy(() -> service.update(5L, validRequest().ruleCode(" eoa-doc-09 ").build()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("EOA-DOC-09");
        verify(ruleRepository, never()).save(any());
    }

    @Test
    void updateThrowsNotFoundForUnknownRule() {
        when(ruleRepository.findById(7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(7L, validRequest().build()))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateRejectsInvalidRequestWithoutTouchingTheRepository() {
        assertThatThrownBy(() -> service.update(5L, validRequest().description("short").build()))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(ruleRepository);
    }

    // ---------- deactivate ----------

    @Test
    void deactivateSwitchesTheRuleOff() {
        when(ruleRepository.findById(5L)).thenReturn(Optional.of(existingRule(5L, "EOA-DOC-01")));
        saveReturnsArgument();

        ComplianceRuleResponse response = service.deactivate(5L);

        assertThat(response.isActive()).isFalse();
    }

    @Test
    void deactivateIsHarmlessOnAnInactiveRule() {
        ComplianceRule rule = existingRule(5L, "EOA-DOC-01");
        rule.setActive(false);
        when(ruleRepository.findById(5L)).thenReturn(Optional.of(rule));
        saveReturnsArgument();

        assertThat(service.deactivate(5L).isActive()).isFalse();
    }

    @Test
    void deactivateThrowsNotFoundForUnknownRule() {
        when(ruleRepository.findById(8L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deactivate(8L)).isInstanceOf(ResourceNotFoundException.class);
        verify(ruleRepository, never()).save(any());
    }
}
