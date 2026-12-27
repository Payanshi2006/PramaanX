package com.aicte.smartverify.security;

import com.aicte.smartverify.document.service.LocalStorageService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PathTraversalSecurityTest {

    @TempDir
    Path tempDir;

    @ParameterizedTest
    @ValueSource(strings = {
            "../secret.pdf",
            "..\\secret.pdf",
            "2026/../../etc/passwd",
            "2026/12/file.pdf\0.png",
            "2026\\12\\file.pdf",
            "/etc/passwd"
    })
    void rejectsTraversalBackslashAndNullByteKeys(String maliciousKey) {
        LocalStorageService storage = new LocalStorageService(tempDir.toString());
        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> storage.resolveSafePath(maliciousKey)
        );
        assertEquals("Invalid storage key", ex.getMessage());
    }

    @Test
    void allowsNormalizedRelativeStorageKey() {
        LocalStorageService storage = new LocalStorageService(tempDir.toString());
        Path resolved = storage.resolveSafePath("2026/12/sample-uuid.pdf");
        assertTrue(resolved.startsWith(tempDir.toAbsolutePath().normalize()));
    }
}
