package com.aicte.smartverify.compliance.service;

import com.aicte.smartverify.compliance.dto.DocumentSnapshot;
import com.aicte.smartverify.compliance.entity.ComplianceResult;
import com.aicte.smartverify.compliance.entity.ComplianceRule;
import com.aicte.smartverify.compliance.repository.ComplianceResultRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Saves one ComplianceResult row per rule. Re-running updates rows instead of duplicating them. */
@Service
@RequiredArgsConstructor
public class ComplianceResultService {

    private final ComplianceEvaluationService evaluationService;
    private final ComplianceResultRepository resultRepository;

    @Transactional
    public List<ComplianceResult> evaluateAndSave(Long applicationId, String category,
                                                  List<DocumentSnapshot> documents) {
        Map<ComplianceRule, RuleOutcome> outcomes =
                evaluationService.evaluate(applicationId, category, documents);

        Map<Long, ComplianceResult> existing = resultRepository.findByApplicationId(applicationId).stream()
                .collect(Collectors.toMap(r -> r.getRule().getId(), Function.identity()));

        List<ComplianceResult> current = new ArrayList<>();
        outcomes.forEach((rule, outcome) -> {
            ComplianceResult result = existing.remove(rule.getId());
            if (result == null) {
                result = ComplianceResult.builder().applicationId(applicationId).rule(rule).build();
            }
            result.recordOutcome(outcome.status(), outcome.reason(), outcome.documentId());
            current.add(result);
        });

        // Rows left over belong to rules that no longer apply.
        resultRepository.deleteAll(existing.values());
        return resultRepository.saveAll(current);
    }
}
