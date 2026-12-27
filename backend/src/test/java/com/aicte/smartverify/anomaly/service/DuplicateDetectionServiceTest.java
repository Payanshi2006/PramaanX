package com.aicte.smartverify.anomaly.service;

import com.aicte.smartverify.anomaly.dto.DuplicateCheckRequest;
import com.aicte.smartverify.anomaly.entity.*;
import com.aicte.smartverify.anomaly.repository.*;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DuplicateDetectionServiceTest {
    @ParameterizedTest
    @CsvSource({"1,abc,false", "2,abc,true", "2,abd,false"})
    void checksBytesAndReusesPair(long application, String bytes, boolean alert,
                                  @TempDir Path dir) throws Exception {
        var versions = mock(VersionFingerprintRepository.class);
        var comparisons = mock(DocumentComparisonRepository.class);
        var anomalies = mock(AnomalyRepository.class);
        var audit = mock(FindingAudit.class);
        var service = new DuplicateDetectionService(audit, versions, comparisons, anomalies);
        service.registerVersion(5, 1, 8, Files.writeString(dir.resolve("original"), "abc"), 3);
        service.registerVersion(5, application, 6, Files.writeString(dir.resolve("copy"), bytes), 3);
        var saved = ArgumentCaptor.forClass(VersionFingerprint.class);
        verify(versions, times(2)).save(saved.capture());
        var source = saved.getAllValues().getFirst();
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                java.util.HexFormat.of().formatHex(source.getDigest()));
        assertEquals(bytes.equals("abc"), java.util.Arrays.equals(source.getDigest(),
                saved.getAllValues().getLast().getDigest()));
        when(versions.findByInstitutionIdAndVersionId(5, 8)).thenReturn(Optional.of(source));
        // Include a false positive to exercise byte verification.
        when(versions.findByInstitutionIdAndDigestAndByteCountOrderByVersionId(5, source.getDigest(), 3))
                .thenReturn(saved.getAllValues());
        var request = new DuplicateCheckRequest(5, 8);
        var results = service.detect(request);
        assertEquals(1, results.size());
        assertEquals(alert, results.getFirst().duplicateAnomaly());
        assertEquals(bytes.equals("abc") ? "MATCH" : "DIFFERENT", results.getFirst().outcome().name());
        var pair = ArgumentCaptor.forClass(DocumentComparison.class);
        verify(comparisons).save(pair.capture());
        assertEquals(6L, pair.getValue().getLeftVersionId());
        assertEquals(8L, pair.getValue().getRightVersionId());
        when(comparisons.findByLeftVersionIdAndRightVersionIdAndMethodAndRuleVersion(
                6, 8, DocumentComparison.Method.SHA256, "1")).thenReturn(Optional.of(pair.getValue()));
        assertEquals(results, service.detect(request));
        verify(comparisons, times(1)).save(any());
        verify(anomalies, times(alert ? 1 : 0)).save(any());
        if (alert) {
            verify(audit).generated(eq(1L), argThat(issue -> "EXACT_DUPLICATE".equals(issue.getAnomalyType())
                    && issue.getSeverity() == AnomalySeverity.HIGH && issue.getComparison() == pair.getValue()));
            verifyNoMoreInteractions(audit);
        } else {
            verifyNoInteractions(audit);
        }
    }
}
