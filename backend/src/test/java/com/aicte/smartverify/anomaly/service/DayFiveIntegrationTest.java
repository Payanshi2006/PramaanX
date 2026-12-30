package com.aicte.smartverify.anomaly.service;

import com.aicte.smartverify.anomaly.controller.AnomalyController;
import com.aicte.smartverify.anomaly.entity.*;
import com.aicte.smartverify.anomaly.repository.*;
import com.aicte.smartverify.application.entity.Application;
import com.aicte.smartverify.auth.repository.UserRepository;
import com.aicte.smartverify.common.exception.ResourceNotFoundException;
import com.aicte.smartverify.document.entity.Document;
import com.aicte.smartverify.document.entity.DocumentVersion;
import com.aicte.smartverify.document.repository.*;
import com.aicte.smartverify.document.service.LocalStorageService;
import com.aicte.smartverify.extraction.entity.*;
import com.aicte.smartverify.extraction.repository.ExtractedDataRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class DayFiveIntegrationTest {
    private final EntityManager em = mock(EntityManager.class);
    private final DocumentVersionRepository versions = mock(DocumentVersionRepository.class);
    private final ExtractedDataRepository extractions = mock(ExtractedDataRepository.class);
    private final AnomalyWorkflow workflow = new AnomalyWorkflow(em, mock(UserRepository.class), mock(FindingAudit.class));

    private Document source(long docId, long versionId, String name) {
        var doc = Document.builder().id(docId).applicationId(7L).currentVersion(2).build();
        var version = DocumentVersion.builder().document(doc).id(versionId).versionNumber(2).build();
        when(versions.findByDocumentIdAndVersionNumber(docId, 2)).thenReturn(Optional.of(version));
        when(em.find(DocumentVersion.class, versionId)).thenReturn(version);
        var data = ExtractedData.builder().id(versionId + 100).documentId(docId).documentVersionId(versionId)
                .extractionStatus(ExtractionStatus.COMPLETED).readable(true)
                .rawText("Institution Name: " + name + "\nRegistration ID: 0012\nValid until: 2027-06-21\nPhone: private")
                .build();
        when(extractions.findFirstByDocumentIdAndDocumentVersionIdOrderByCreatedAtDescIdDesc(docId, versionId))
                .thenReturn(Optional.of(data));
        return doc;
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(strings = {"disabled", "disconnected", "available"})
    void officerAnalysisCombinesCurrentExtractionsAndValidatedAdvisoryOnce(String mode) throws Exception {
        boolean disabled = mode.equals("disabled");
        boolean offline = !mode.equals("available");
        var documents = mock(DocumentRepository.class);
        var pairs = mock(DocumentComparisonRepository.class);
        var anomalies = mock(AnomalyRepository.class);
        when(em.find(Application.class, 7L, LockModeType.PESSIMISTIC_WRITE)).thenReturn(mock(Application.class));
        var a = source(21, 31, "City College");
        var b = source(22, 32, "C?ty College");
        when(documents.findByApplicationIdOrderByCreatedAtDesc(7L)).thenReturn(List.of(b, a));
        var stored = new ArrayList<DocumentComparison>();
        when(pairs.existingRules(DocumentComparison.Method.FIELDS, List.of(31L, 32L)))
                .thenAnswer(call -> stored.stream().map(DocumentComparison::getRuleVersion)
                        .collect(java.util.stream.Collectors.toSet()));
        when(pairs.save(any())).thenAnswer(call -> {
            DocumentComparison pair = call.getArgument(0);
            ReflectionTestUtils.setField(pair, "id", 45L);
            stored.add(pair);
            return pair;
        });
        when(pairs.findByLeftVersionIdAndRightVersionIdAndMethodAndRuleVersion(
                eq(31L), eq(32L), eq(DocumentComparison.Method.FIELDS), anyString()))
                .thenAnswer(call -> stored.stream().findFirst());
        when(em.find(DocumentComparison.class, 45L, LockModeType.PESSIMISTIC_WRITE))
                .thenAnswer(call -> stored.getFirst());
        var client = mock(GeminiService.class);
        var json = """
                {"version":"1","findings":[{"field":"institution_name","reason":"MISMATCH","severity":"MEDIUM"}]}
                """;
        String response = GeminiPrompt.JSON.writeValueAsString(Map.of("candidates", List.of(Map.of(
                "finishReason", "STOP", "content", Map.of("parts", List.of(
                        Map.of("text", "```json\n" + json.substring(0, 15)),
                        Map.of("text", json.substring(15) + "```")))))));
        when(client.generate(any(), anyString())).thenReturn("\uFEFF" + response);
        var audit = mock(FindingAudit.class);
        var local = new CrossDocumentService(audit, em, documents, versions, extractions, pairs, anomalies);
        if (mode.equals("disconnected")) {
            when(client.generate(any(), anyString())).thenThrow(new java.io.IOException("Network unavailable"));
        }
        var comparison = new GeminiComparison(new GeminiClientConfig(disabled ? "" : "test", "model"), client);
        var attempts = new GeminiAnalysisService(comparison, mock(AiAnalysisRepository.class));
        var service = new ApplicationAnalysis(audit, local, pairs, comparison, attempts,
                new TransactionTemplate(mock(PlatformTransactionManager.class)), em);
        var controller = new AnomalyController(service, workflow, mock(LocalStorageService.class));
        var mvc = MockMvcBuilders.standaloneSetup(controller).build();
        var officer = new TestingAuthenticationToken("officer", "", "ROLE_OFFICER");
        mvc.perform(post("/api/validation/7/analyze").principal(officer))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.newFindings").value(offline ? 1 : 2))
                .andExpect(jsonPath("$.data.aiFailures").value(offline ? 1 : 0));
        assertEquals(0, service.analyze(7).newFindings());
        if (offline) {
            if (disabled) verifyNoInteractions(client);
            else verify(client, times(2)).generate(any(), anyString());
            verify(anomalies).saveAll(any());
            verify(audit).generated(eq(7L), argThat(row -> "MISMATCH".equals(row.getAnomalyType())));
            verify(em, never()).persist(any(Anomaly.class));
            return;
        }
        verify(client).generate(any(), argThat(body -> body.contains("c?ty college") && !body.contains("private")));
        verify(anomalies).saveAll(any());
        verify(audit, times(2)).generated(eq(7L), any());
        verify(em).persist(argThat(value -> value instanceof Anomaly row && row.getAnalysis() != null
                && row.getAnalysis().getDocumentVersionId() == 32L && !row.getEvidence().contains("College")));
    }

    @Test
    void oneHistoryQueryForAll190Pairs() {
        var docs = mock(DocumentRepository.class);
        var pairs = mock(DocumentComparisonRepository.class);
        when(em.find(Application.class, 7L, LockModeType.PESSIMISTIC_WRITE)).thenReturn(mock(Application.class));
        var inputs = java.util.stream.LongStream.rangeClosed(1, 20)
                .mapToObj(i -> source(i, i + 30, "City College")).toList();
        when(docs.findByApplicationIdOrderByCreatedAtDesc(7L)).thenReturn(inputs);
        var local = new CrossDocumentService(mock(FindingAudit.class), em, docs, versions, extractions,
                pairs, mock(AnomalyRepository.class));
        assertEquals(190, local.analyze(7).summary().pairsChecked());
        verify(pairs).existingRules(eq(DocumentComparison.Method.FIELDS), anyList());
        verify(pairs, never()).findByLeftVersionIdAndRightVersionIdAndMethodAndRuleVersion(
                anyLong(), anyLong(), any(), anyString());
        verify(pairs, times(190)).save(any());
    }

    @Test
    void evidenceLookupRejectsSubstitutedDocumentOrVersion() {
        source(21, 31, "City College");
        var pair = new DocumentComparison();
        pair.setLeftVersionId(31L);
        pair.setRightVersionId(32L);
        var finding = Anomaly.exactDuplicate(pair);
        when(em.find(Anomaly.class, 44L)).thenReturn(finding);
        assertEquals(31L, workflow.evidence(44, 21, 31).getId());
        assertThrows(ResourceNotFoundException.class, () -> workflow.evidence(44, 22, 31));
        assertThrows(ResourceNotFoundException.class, () -> workflow.evidence(44, 21, 33));
    }
}
