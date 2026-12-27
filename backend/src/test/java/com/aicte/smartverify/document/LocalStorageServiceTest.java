package com.aicte.smartverify.document;

import com.aicte.smartverify.document.service.LocalStorageService;
import com.aicte.smartverify.document.service.StorageKeyGenerator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LocalStorageServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void storesFileAndComputesExactSha256Digest() throws Exception {
        LocalStorageService storage = new LocalStorageService(tempDir.toString());
        byte[] payload = "%PDF-1.7\nHello PramaanX".getBytes(StandardCharsets.UTF_8);

        LocalStorageService.StoredFile stored = storage.store(
                new ByteArrayInputStream(payload),
                "2026/12/sample-uuid.pdf"
        );

        assertEquals("2026/12/sample-uuid.pdf", stored.storageKey());
        assertEquals(payload.length, stored.fileSizeBytes());

        byte[] expectedDigest = MessageDigest.getInstance("SHA-256").digest(payload);
        assertArrayEquals(expectedDigest, stored.sha256Digest());

        Path storedPath = storage.resolveSafePath(stored.storageKey());
        assertTrue(Files.exists(storedPath));
        assertArrayEquals(payload, Files.readAllBytes(storedPath));
    }

    @Test
    void rejectsPathTraversalStorageKeys() {
        LocalStorageService storage = new LocalStorageService(tempDir.toString());

        assertThrows(
                IllegalArgumentException.class,
                () -> storage.resolveSafePath("../../outside.pdf")
        );
    }

    @Test
    void generatesSafeUuidKeysAndSanitizesFilenames() {
        StorageKeyGenerator generator = new StorageKeyGenerator();

        String key = generator.generateStorageKey("application/pdf");
        assertTrue(key.endsWith(".pdf"));
        assertFalse(key.contains(".."));

        assertEquals("evil.pdf", generator.sanitizeOriginalFilename("../../dir\\evil.pdf"));
        assertEquals("document", generator.sanitizeOriginalFilename("   "));
    }

    @Test
    void rejectsAbsoluteBlankAndNestedTraversalStorageKeys() {
        LocalStorageService storage = new LocalStorageService(tempDir.toString());

        assertThrows(IllegalArgumentException.class, () -> storage.resolveSafePath("   "));
        assertThrows(IllegalArgumentException.class, () -> storage.resolveSafePath(null));
        assertThrows(IllegalArgumentException.class, () -> storage.resolveSafePath("2026/../../outside.pdf"));
        assertThrows(IllegalArgumentException.class, () -> storage.resolveSafePath(tempDir.getParent().resolve("escape.pdf").toString()));
    }
}
