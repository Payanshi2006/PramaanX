package com.aicte.smartverify.document.controller;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class DocumentFileControllerTest {

    @Test
    void sanitizesControlCharactersAndPathSeparatorsFromFilename() {
        String sanitized = DocumentFileController.sanitizeFilename("fire\r\nnoc/..\\evil\".pdf", 42L);
        assertFalse(sanitized.contains("\r"));
        assertFalse(sanitized.contains("\n"));
        assertFalse(sanitized.contains("/"));
        assertFalse(sanitized.contains("\\"));
        assertFalse(sanitized.contains("\""));
    }

    @Test
    void fallsBackToDocumentIdWhenFilenameIsBlank() {
        assertEquals("document-7", DocumentFileController.sanitizeFilename("   ", 7L));
        assertEquals("document-9", DocumentFileController.sanitizeFilename(null, 9L));
    }

    @Test
    void fallsBackToOctetStreamWhenMimeTypeIsInvalid() {
        assertEquals(MediaType.APPLICATION_OCTET_STREAM, DocumentFileController.resolveMediaType("not a mime"));
        assertEquals(MediaType.APPLICATION_OCTET_STREAM, DocumentFileController.resolveMediaType(null));
        assertEquals(MediaType.APPLICATION_PDF, DocumentFileController.resolveMediaType("application/pdf"));
    }
}
