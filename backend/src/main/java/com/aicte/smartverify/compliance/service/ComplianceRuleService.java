package com.aicte.smartverify.compliance.service;

import com.aicte.smartverify.common.exception.ResourceNotFoundException;
import com.aicte.smartverify.compliance.dto.ComplianceRuleRequest;
import com.aicte.smartverify.compliance.dto.ComplianceRuleResponse;
import com.aicte.smartverify.compliance.entity.ComplianceRule;
import com.aicte.smartverify.compliance.entity.RuleType;
import com.aicte.smartverify.compliance.repository.ComplianceRuleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Create, read, update and deactivate configurable compliance rules.
 *
 * <p>Bad input (invalid fields, duplicate code) raises {@link IllegalArgumentException}, which the
 * shared exception handler turns into a 400 response. A missing rule raises
 * {@link ResourceNotFoundException}, which becomes a 404.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ComplianceRuleService {

    private final ComplianceRuleRepository ruleRepository;
    private final ComplianceRuleValidator validator;

    @Transactional
    public ComplianceRuleResponse create(ComplianceRuleRequest request) {
        validator.validateOrThrow(request);

        String code = validator.normalizeCode(request.getRuleCode());
        if (ruleRepository.existsByRuleCodeIgnoreCase(code)) {
            throw new IllegalArgumentException("Compliance rule already exists with code: " + code);
        }

        ComplianceRule rule = new ComplianceRule();
        apply(rule, request, code);
        ComplianceRule saved = ruleRepository.save(rule);
        log.info("Created compliance rule {} (id={})", saved.getRuleCode(), saved.getId());
        return ComplianceRuleResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public ComplianceRuleResponse getById(Long id) {
        return ComplianceRuleResponse.from(findOrThrow(id));
    }

    /** Lists rules. Any filter that is null is ignored. */
    @Transactional(readOnly = true)
    public List<ComplianceRuleResponse> list(String category, RuleType ruleType, Boolean active) {
        String normalizedCategory = validator.normalizeToken(category);
        return ruleRepository.search(normalizedCategory, ruleType, active).stream()
                .map(ComplianceRuleResponse::from)
                .toList();
    }

    @Transactional
    public ComplianceRuleResponse update(Long id, ComplianceRuleRequest request) {
        validator.validateOrThrow(request);

        ComplianceRule rule = findOrThrow(id);
        String code = validator.normalizeCode(request.getRuleCode());
        if (ruleRepository.existsByRuleCodeIgnoreCaseAndIdNot(code, id)) {
            throw new IllegalArgumentException("Compliance rule already exists with code: " + code);
        }

        apply(rule, request, code);
        ComplianceRule saved = ruleRepository.save(rule);
        log.info("Updated compliance rule {} (id={})", saved.getRuleCode(), saved.getId());
        return ComplianceRuleResponse.from(saved);
    }

    /**
     * Switches a rule off instead of deleting it, because compliance results refer to it.
     * Calling this on an already inactive rule is harmless.
     */
    @Transactional
    public ComplianceRuleResponse deactivate(Long id) {
        ComplianceRule rule = findOrThrow(id);
        rule.deactivate();
        ComplianceRule saved = ruleRepository.save(rule);
        log.info("Deactivated compliance rule {} (id={})", saved.getRuleCode(), saved.getId());
        return ComplianceRuleResponse.from(saved);
    }

    /** Active rules for a category, as entities, for the compliance evaluation engine. */
    @Transactional(readOnly = true)
    public List<ComplianceRule> findActiveRules(String category) {
        String normalizedCategory = validator.normalizeToken(category);
        if (normalizedCategory == null) {
            return List.of();
        }
        return ruleRepository.findByApplicationCategoryIgnoreCaseAndActiveTrueOrderByRuleCodeAsc(normalizedCategory);
    }

    private ComplianceRule findOrThrow(Long id) {
        return ruleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Compliance rule", "id", id));
    }

    /** Copies request fields onto the rule. Optional flags are changed only when provided. */
    private void apply(ComplianceRule rule, ComplianceRuleRequest request, String code) {
        rule.setRuleCode(code);
        rule.setDescription(request.getDescription().trim());
        rule.setApplicationCategory(validator.normalizeToken(request.getApplicationCategory()));
        rule.setRuleType(request.getRuleType());
        rule.setRequiredDocumentType(validator.normalizeToken(request.getRequiredDocumentType()));
        if (request.getMandatory() != null) {
            rule.setMandatory(request.getMandatory());
        }
        if (request.getActive() != null) {
            rule.setActive(request.getActive());
        }
    }
}
