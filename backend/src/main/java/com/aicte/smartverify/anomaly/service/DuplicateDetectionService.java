package com.aicte.smartverify.anomaly.service;

import com.aicte.smartverify.anomaly.dto.DuplicateCheckRequest;
import com.aicte.smartverify.anomaly.dto.DuplicateResult;
import com.aicte.smartverify.anomaly.entity.*;
import com.aicte.smartverify.anomaly.repository.*;
import com.aicte.smartverify.anomaly.util.Sha256HashUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static com.aicte.smartverify.anomaly.entity.DocumentComparison.Method.SHA256;
import static com.aicte.smartverify.anomaly.entity.DocumentComparison.Outcome.*;

@Service
@RequiredArgsConstructor
public class DuplicateDetectionService {
    private final FindingAudit audit;
    private static final String RULE = "1";
    private final VersionFingerprintRepository versions;
    private final DocumentComparisonRepository comparisons;
    private final AnomalyRepository anomalies;

    // Only the storage service supplies this immutable path and the trusted version metadata.
    @Transactional(rollbackFor = IOException.class)
    public void registerVersion(long institutionId, long applicationId, long versionId,
                                Path storedFile, long expectedSize) throws IOException {
        Path file = storedFile.toRealPath();
        if (Files.size(file) != expectedSize) {
            throw new IOException("Incomplete document version");
        }
        VersionFingerprint version = new VersionFingerprint();
        version.setInstitutionId(institutionId);
        version.setApplicationId(applicationId);
        version.setVersionId(versionId);
        version.setStoragePath(file.toString());
        version.setByteCount(expectedSize);
        try (var input = Files.newInputStream(file)) {
            version.setDigest(Sha256HashUtil.hash(input));
        }
        versions.save(version);
    }

    // Run after registration commits. Lock the entire matching group before checking prior results.
    @Transactional(rollbackFor = IOException.class, isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public List<DuplicateResult> detect(DuplicateCheckRequest request) throws IOException {
        var source = versions.findByInstitutionIdAndVersionId(request.institutionId(), request.versionId())
                .orElseThrow(() -> new IllegalArgumentException("Unknown document version"));
        var candidates = versions.findByInstitutionIdAndDigestAndByteCountOrderByVersionId(
                request.institutionId(), source.getDigest(), source.getByteCount());
        List<DuplicateResult> results = new ArrayList<>();
        for (var other : candidates) {
            if (other.getVersionId().equals(source.getVersionId())) continue;
            long left = Math.min(source.getVersionId(), other.getVersionId());
            long right = Math.max(source.getVersionId(), other.getVersionId());
            var previous = comparisons.findByLeftVersionIdAndRightVersionIdAndMethodAndRuleVersion(
                    left, right, SHA256, RULE);
            boolean differentApplications = !source.getApplicationId().equals(other.getApplicationId());
            DocumentComparison pair;
            if (previous.isPresent()) {
                pair = previous.get();
            } else {
                boolean equal = Files.mismatch(Path.of(source.getStoragePath()), Path.of(other.getStoragePath())) == -1;
                pair = new DocumentComparison();
                pair.setLeftVersionId(left);
                pair.setRightVersionId(right);
                pair.setMethod(SHA256);
                pair.setRuleVersion(RULE);
                pair.setOutcome(equal ? MATCH : DIFFERENT);
                comparisons.save(pair);
                if (equal && differentApplications) {
                    var finding = Anomaly.exactDuplicate(pair);
                    anomalies.save(finding);
                    audit.generated(source.getApplicationId(), finding);
                }
            }
            results.add(new DuplicateResult(other.getVersionId(), pair.getOutcome(),
                    differentApplications && pair.getOutcome() == MATCH));
        }
        return results;
    }
}
