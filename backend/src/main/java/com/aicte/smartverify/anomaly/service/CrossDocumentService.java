package com.aicte.smartverify.anomaly.service;

import com.aicte.smartverify.anomaly.entity.*;
import com.aicte.smartverify.anomaly.repository.*;
import com.aicte.smartverify.application.entity.Application;
import com.aicte.smartverify.common.exception.ResourceNotFoundException;
import com.aicte.smartverify.document.entity.DocumentStatus;
import com.aicte.smartverify.document.repository.*;
import com.aicte.smartverify.extraction.entity.ExtractionStatus;
import com.aicte.smartverify.extraction.repository.ExtractedDataRepository;
import jakarta.persistence.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CrossDocumentService {
    private final FindingAudit audit;
    private final EntityManager em;
    private final DocumentRepository documents;
    private final DocumentVersionRepository versions;
    private final ExtractedDataRepository extractions;
    private final DocumentComparisonRepository comparisons;
    private final AnomalyRepository anomalies;

    public record Summary(int documentsChecked, int skipped, int pairsChecked, int newFindings) {}
    record Source(long id, long extractionId, Map<String, String> fields) {
        @Override
        public String toString() {
            return "Source[id=" + id + ", extractionId=" + extractionId + "]";
        }
    }

    record Plan(Summary summary, List<Source> sources) {}

    @Transactional
    Plan analyze(long applicationId) {
        if (em.find(Application.class, applicationId, LockModeType.PESSIMISTIC_WRITE) == null)
            throw new ResourceNotFoundException("Application not found");
        var sources = new ArrayList<Source>();
        var active = documents.findByApplicationIdOrderByCreatedAtDesc(applicationId).stream()
                .filter(doc -> doc.getStatus() != DocumentStatus.ARCHIVED).toList();
        for (var doc : active) {
            var version = versions.findByDocumentIdAndVersionNumber(doc.getId(), doc.getCurrentVersion());
            if (version.isEmpty()) continue;
            Long id = version.get().getId();
            extractions.findFirstByDocumentIdAndDocumentVersionIdOrderByCreatedAtDescIdDesc(doc.getId(), id)
                    .filter(row -> row.isReadable()
                            && row.getExtractionStatus() == ExtractionStatus.COMPLETED)
                    .map(row -> new Source(id, row.getId(), FieldRules.extract(row.getRawText())))
                    .filter(source -> !source.fields().isEmpty())
                    .ifPresent(sources::add);
        }
        sources.sort(Comparator.comparingLong(Source::id));
        // Each rule key includes both globally unique extraction IDs, in version order.
        Set<String> completed = sources.size() < 2 ? Set.of() : comparisons.existingRules(
                DocumentComparison.Method.FIELDS, sources.stream().map(Source::id).toList());
        int added = 0;
        for (int i = 0; i < sources.size(); i++) {
            for (int j = i + 1; j < sources.size(); j++) {
                var left = sources.get(i);
                var right = sources.get(j);
                if (!completed.contains(ruleKey(left, right))) added += compare(applicationId, left, right);
            }
        }
        int n = sources.size();
        return new Plan(new Summary(n, active.size() - n, n * (n - 1) / 2, added), sources);
    }

    static String ruleKey(Source left, Source right) {
        return "f2-" + Long.toString(left.extractionId(), 36) + "-" + Long.toString(right.extractionId(), 36);
    }

    private int compare(long applicationId, Source left, Source right) {
        var method = DocumentComparison.Method.FIELDS;
        // A corrected extraction must be rechecked even when the underlying upload is unchanged.
        String rule = ruleKey(left, right);
        var pair = new DocumentComparison();
        pair.setLeftVersionId(left.id());
        pair.setRightVersionId(right.id());
        pair.setMethod(method);
        pair.setRuleVersion(rule);
        var findings = FieldRules.compare(pair, left.fields(), right.fields());
        pair.setOutcome(findings.isEmpty() ? DocumentComparison.Outcome.MATCH
                : findings.stream().anyMatch(f -> f.getAnomalyType().equals("MISMATCH"))
                ? DocumentComparison.Outcome.DIFFERENT : DocumentComparison.Outcome.INCONCLUSIVE);
        comparisons.save(pair);
        anomalies.saveAll(findings);
        findings.forEach(row -> audit.generated(applicationId, row));
        return findings.size();
    }
}
