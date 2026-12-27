package com.aicte.smartverify.anomaly.service;

import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GeminiPrivacyTest {
    private final GeminiService client = mock(GeminiService.class);
    private final GeminiComparison comparison = new GeminiComparison(
            new GeminiClientConfig("synthetic-key", "test-model"), client);
    private final Map<String, GeminiInput> fields = new HashMap<>(Map.of(
            "institution_name", new GeminiInput("College", "College", true),
            "registration_id", new GeminiInput("007", "007", true),
            "valid_until", new GeminiInput("2028-01-01", "private-unreadable", false)));

    @Test
    void onlyAllowedFieldsReachProviderAndUnreadableTextIsRemoved() throws Exception {
        for (String key : List.of("phone", "email", "address", "raw_text", "reviewer", "certificate_id")) {
            fields.put(key, new GeminiInput("private-" + key, "private-" + key, true));
        }
        when(client.generate(any(), anyString())).thenReturn("{}");
        comparison.run(fields);
        var body = ArgumentCaptor.forClass(String.class);
        verify(client).generate(any(), body.capture());
        assertFalse(body.getValue().contains("private-"));
        assertFalse(body.getValue().contains("synthetic-key"));
        var json = GeminiPrompt.JSON;
        var text = json.readTree(body.getValue()).at("/contents/0/parts/0/text").asString();
        var data = json.readTree(text);
        assertEquals(Set.of("institution_name", "registration_id", "valid_until"), data.propertyNames());
        assertTrue(data.at("/valid_until/observed").isNull());
        assertFalse(data.at("/valid_until/readable").asBoolean());
        assertEquals("007", data.at("/registration_id/observed").asString());
    }

    @ParameterizedTest
    @ValueSource(strings = {"user@example.org", "College\nphone: 123", "College\tprivate"})
    void rejectsSensitiveOrMultilineTextBeforeNetwork(String value) {
        fields.put("institution_name", new GeminiInput("College", value, true));
        assertEquals("INVALID_INPUT", comparison.run(fields).error());
        verifyNoInteractions(client);
    }
}
