package com.aicte.smartverify.extraction.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TempFileCleanupHelperTest {

    private final TempFileCleanupHelper helper = new TempFileCleanupHelper();

    @TempDir
    Path tempDir;

    @Test
    void deletesExistingTempFileAndIgnoresNullOrMissing() throws IOException {
        Path file = Files.writeString(tempDir.resolve("ocr-page.tmp"), "temp");
        assertTrue(helper.deleteQuietly(file));
        assertFalse(Files.exists(file));
        assertFalse(helper.deleteQuietly(file));
        assertFalse(helper.deleteQuietly(null));
    }

    @Test
    void deletesAllExistingFilesInCollection() throws IOException {
        Path first = Files.writeString(tempDir.resolve("one.tmp"), "1");
        Path second = Files.writeString(tempDir.resolve("two.tmp"), "2");
        Path missing = tempDir.resolve("missing.tmp");

        assertEquals(2, helper.deleteAllQuietly(List.of(first, second, missing)));
        assertFalse(Files.exists(first));
        assertFalse(Files.exists(second));
    }

    @Test
    void scopedTempFileDeletesAutomaticallyOnClose() throws IOException {
        Path created;
        try (TempFileCleanupHelper.ScopedTempFile temp = helper.createTempFile("m2-ocr-", ".tmp")) {
            created = temp.path();
            assertTrue(Files.exists(created));
        }
        assertFalse(Files.exists(created));
    }
}
