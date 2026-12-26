package com.aicte.smartverify.anomaly.service;

import com.aicte.smartverify.anomaly.entity.*;
import com.aicte.smartverify.anomaly.repository.DocumentComparisonRepository;
import com.aicte.smartverify.anomaly.service.CrossDocumentService.Source;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
public class ApplicationAnalysis {
    private final FindingAudit audit;
    private final CrossDocumentService local;
    private final DocumentComparisonRepository comparisons;
    private final GeminiComparison gemini;
    private final GeminiAnalysisService attempts;
    private final TransactionTemplate transactions;
    private final EntityManager em;

    public record Summary(int documentsChecked, int skipped, int pairsChecked, int newFindings, int aiFailures) {}

    public Summary analyze(long id) {
        var plan = local.analyze(id);
        var summary = plan.summary();
        int added = summary.newFindings();
        int failed = 0;
        // Sources are in stable version order. Never infer expected fields from partial OCR.
        var reference = plan.sources().stream().filter(s -> complete(s.fields())).findFirst();
        if (reference.isPresent()) {
            var ref = reference.get();
            for (var target : plan.sources()) {
                if (target == ref || !ambiguous(target.fields())) continue;
                var left = ref.id() < target.id() ? ref : target;
                var right = left == ref ? target : ref;
                var pair = comparisons.findByLeftVersionIdAndRightVersionIdAndMethodAndRuleVersion(
                        left.id(), right.id(), DocumentComparison.Method.FIELDS,
                        CrossDocumentService.ruleKey(left, right)).orElseThrow();
                if (pair.getAdvisoryAnalysis() != null) continue;
                var fields = inputs(ref, target);
                // No application lock or transaction is held while waiting for the provider.
                var result = gemini.run(fields);
                if (result.error() != null) failed++;
                added += transactions.execute(status -> persist(id, pair.getId(), ref, target, fields, result));
            }
        }
        return new Summary(summary.documentsChecked(), summary.skipped(), summary.pairsChecked(), added, failed);
    }

    private static boolean complete(Map<String, String> fields) {
        return GeminiInput.FIELDS.stream().allMatch(k -> !fields.getOrDefault(k, "").isBlank())
                && !ambiguous(fields);
    }

    private static boolean ambiguous(Map<String, String> fields) {
        String date = fields.getOrDefault("valid_until", "");
        return (!date.isBlank() && DateConsistency.parse(date).isEmpty())
                || GeminiInput.FIELDS.stream().map(k -> fields.getOrDefault(k, ""))
                        .anyMatch(v -> v.contains("?") || v.contains("�"));
    }

    static Map<String, GeminiInput> inputs(Source ref, Source target) {
        var fields = new HashMap<String, GeminiInput>();
        for (String key : GeminiInput.FIELDS) {
            String expected = ref.fields().get(key);
            String observed = target.fields().getOrDefault(key, "");
            boolean readable = true;
            if (key.equals("institution_name")) {
                expected = InstitutionNames.normalize(expected);
                observed = InstitutionNames.normalize(observed);
            } else if (key.equals("valid_until")) {
                expected = DateConsistency.parse(expected).orElseThrow().toString();
                var date = DateConsistency.parse(observed);
                readable = observed.isBlank() || date.isPresent();
                observed = date.map(Object::toString).orElse(null);
            }
            fields.put(key, new GeminiInput(expected, observed, readable));
        }
        return fields;
    }

    private int persist(long applicationId, long pairId, Source ref, Source target, Map<String, GeminiInput> fields,
                        GeminiComparison.Result result) {
        var pair = em.find(DocumentComparison.class, pairId, LockModeType.PESSIMISTIC_WRITE);
        em.refresh(pair);
        if (pair.getAdvisoryAnalysis() != null) return 0;
        var attempt = attempts.save(target.id(), result);
        if (result.error() != null) return 0;
        pair.setAdvisoryAnalysis(attempt);
        var findings = GeminiPrompt.JSON.readTree(result.json()).get("findings");
        for (var finding : findings) {
            var row = new Anomaly();
            String key = finding.get("field").asString();
            row.setAnalysis(attempt);
            row.setFieldName(key);
            row.setAnomalyType(finding.get("reason").asString());
            row.setSeverity(AnomalySeverity.valueOf(finding.get("severity").asString()));
            var values = fields.get(key);
            row.setEvidence(FindingEvidence.build(key, ref.id(), target.id(), values.expected(), values.observed()));
            em.persist(row);
            audit.generated(applicationId, row);
        }
        return findings.size();
    }
}
