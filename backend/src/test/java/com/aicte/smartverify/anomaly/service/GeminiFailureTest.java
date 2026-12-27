package com.aicte.smartverify.anomaly.service;

import com.aicte.smartverify.anomaly.entity.AiAnalysis;
import com.aicte.smartverify.anomaly.repository.AiAnalysisRepository;
import java.io.IOException;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GeminiFailureTest {
    private final GeminiService client = mock(GeminiService.class);
    private final AiAnalysisRepository attempts = mock(AiAnalysisRepository.class);
    private final Map<String, GeminiInput> fields = Map.of(
            "registration_id", new GeminiInput("0007", "7", true),
            "institution_name", new GeminiInput("College", "College", true),
            "valid_until", new GeminiInput("2028-01-01", "2028-01-01", true));

    private void assertFailure(String key, String code) {
        var comparison = new GeminiComparison(new GeminiClientConfig(key, "test-model"), client);
        var output = new GeminiAnalysisService(comparison, attempts).analyze(19, fields);
        assertEquals(AiAnalysis.Status.FAILED, output.status());
        assertEquals(code, output.errorCode());
        assertNull(output.resultJson());
        verify(attempts).save(argThat(row -> row.getDocumentVersionId() == 19L
                && row.getRunStatus() == AiAnalysis.Status.FAILED && code.equals(row.getErrorCode())
                && row.getResultJson() == null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "  ", "\t"})
    void absentKeySkipsNetwork(String key) {
        assertFailure(key, "AI_UNAVAILABLE");
        verifyNoInteractions(client);
    }

    @Test
    void providerDowntimeIsNotACleanComparison() throws Exception {
        when(client.generate(any(), anyString())).thenThrow(new IOException("private provider error"));
        assertFailure("test", "AI_UNAVAILABLE");
        verify(client).generate(any(), anyString());
    }

    @ParameterizedTest
    @ValueSource(strings = {"null", "[]", "{}", "{\"candidates\":[]}", "{\"candidates\":[null]}"})
    void rejectsInvalidProviderEnvelope(String envelope) throws Exception {
        when(client.generate(any(), anyString())).thenReturn(envelope);
        assertFailure("test", "INVALID_RESPONSE");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "[]", "{", "null", "{\"version\":1,\"findings\":[]}",
            "{\"version\":\"1\",\"findings\":null}", "{\"version\":\"1\",\"findings\":[null]}",
            "{\"version\":\"1\",\"findings\":[F,F]}", "{\"version\":\"1\",\"findings\":[F]} trailing"})
    void rejectsBrokenPayloadInsideSuccessfulEnvelope(String template) throws Exception {
        String finding = """
                {"field":"registration_id","reason":"MISMATCH","severity":"HIGH"}
                """;
        String payload = template.replace("[F,F]", "[" + finding + "," + finding + "]")
                .replace("[F]", "[" + finding + "]");
        var parts = List.of(Map.of("text", payload));
        var candidate = Map.of("finishReason", "STOP", "content", Map.of("parts", parts));
        when(client.generate(any(), anyString())).thenReturn(
                GeminiPrompt.JSON.writeValueAsString(Map.of("candidates", List.of(candidate))));
        assertFailure("test", "INVALID_RESPONSE");
        verify(client).generate(any(), anyString());
    }
}
