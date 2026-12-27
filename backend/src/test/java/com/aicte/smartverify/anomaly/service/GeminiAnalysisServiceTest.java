package com.aicte.smartverify.anomaly.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.aicte.smartverify.anomaly.entity.AiAnalysis;
import com.aicte.smartverify.anomaly.repository.AiAnalysisRepository;
import java.net.http.HttpTimeoutException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class GeminiAnalysisServiceTest {
    private final GeminiService client = mock(GeminiService.class);
    private final AiAnalysisRepository repository = mock(AiAnalysisRepository.class);
    private final GeminiClientConfig config = new GeminiClientConfig("secret", "test-model");
    private final GeminiAnalysisService service = new GeminiAnalysisService(
            new GeminiComparison(config, client), repository);
    private final Map<String, GeminiInput> fields = new HashMap<>(Map.of(
            "institution_name", new GeminiInput("College", "College", true),
            "registration_id", new GeminiInput("0012", "12", true),
            "valid_until", new GeminiInput("2028", "2028", true)));
    private static final String VALID = """
            {"version":"1","findings":[{"field":"registration_id","reason":"MISMATCH","severity":"HIGH"}]}
            """.strip();

    private String envelope(String text) {
        return GeminiPrompt.JSON.writeValueAsString(Map.of("candidates", List.of(Map.of(
                "finishReason", "STOP", "content", Map.of("parts", List.of(Map.of("text", text)))))));
    }

    @Test
    void persistsValidatedAdvisoryWithoutExtraFields() throws Exception {
        fields.put("phone", new GeminiInput("private", "private", true));
        when(client.generate(eq(config), anyString())).thenReturn(envelope(VALID));
        var output = service.analyze(7, fields);
        assertTrue(output.advisory());
        assertEquals(AiAnalysis.Status.SUCCEEDED, output.status());
        var expected = GeminiPrompt.JSON.readTree(VALID);
        assertEquals(expected, GeminiPrompt.JSON.readTree(output.resultJson()));
        verify(client).generate(eq(config), argThat(body ->
                !body.contains("private") && !body.contains("secret") && body.contains("0012")));
        var saved = ArgumentCaptor.forClass(AiAnalysis.class);
        verify(repository).save(saved.capture());
        assertEquals(7L, saved.getValue().getDocumentVersionId());
        assertEquals(expected, GeminiPrompt.JSON.readTree(saved.getValue().getResultJson()));
    }

    @Test
    void skipsUnavailableOrIncompleteRequests() {
        var disabled = new GeminiComparison(new GeminiClientConfig("", "model"), client);
        assertEquals("AI_UNAVAILABLE", disabled.run(fields).error());
        fields.remove("valid_until");
        assertEquals("INVALID_INPUT", service.analyze(7, fields).errorCode());
        verifyNoInteractions(client);
    }

    @Test
    void timeoutIsNeverClean() throws Exception {
        when(client.generate(any(), anyString())).thenThrow(new HttpTimeoutException("private"));
        var output = service.analyze(7, fields);
        verify(client, times(2)).generate(any(), anyString());
        assertEquals("TIMEOUT", output.errorCode());
        assertNull(output.resultJson());
        verify(repository).save(argThat(row -> row.getRunStatus() == AiAnalysis.Status.FAILED
                && "TIMEOUT".equals(row.getErrorCode())));
    }

    @Test
    void rejectsMalformedOrInconsistentResponses() throws Exception {
        for (String bad : List.of("{", envelope("{"), envelope(VALID + "{}"),
                envelope(VALID.replace("HIGH", "LOW")),
                envelope(VALID.replace("{", "{\"extra\":1,")),
                envelope(VALID.replace("\"version\"", "\"version\":\"1\",\"version\"")),
                envelope("{\"version\":\"1\",\"findings\":[]}"))) {
            when(client.generate(any(), anyString())).thenReturn(bad);
            var output = service.analyze(7, fields);
            assertEquals(AiAnalysis.Status.FAILED, output.status());
            assertEquals("INVALID_RESPONSE", output.errorCode());
            assertNull(output.resultJson());
        }
    }

    @Test
    void retryRecoversWithoutPersistingAnIntermediateFailure() throws Exception {
        when(client.generate(any(), anyString())).thenThrow(new HttpTimeoutException("private"))
                .thenReturn(envelope(VALID));
        assertEquals(AiAnalysis.Status.SUCCEEDED, service.analyze(7, fields).status());
        verify(repository).save(any());
    }

    @Test
    void diagnosticsExcludeOcrAndPromptValues() {
        assertFalse(fields.toString().contains("College"));
        assertFalse(new CrossDocumentService.Source(1, 2, Map.of("address", "private")).toString().contains("private"));
        assertFalse(new GeminiComparison.Result(VALID, null).toString().contains("registration_id"));
    }
}
