package com.aicte.smartverify.extraction.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;

/**
 * Utility component for creating and reliably deleting temporary files used during
 * PDF rendering and OCR processing.
 */
@Slf4j
@Component
public class TempFileCleanupHelper {

    /**
     * Deletes a temporary file if it exists, logging a warning instead of propagating
     * cleanup I/O failures that could mask a primary extraction error.
     */
    public boolean deleteQuietly(Path path) {
        if (path == null) {
            return false;
        }
        try {
            return Files.deleteIfExists(path);
        } catch (IOException ex) {
            log.warn("Failed to remove temporary OCR file: {}", path.getFileName(), ex);
            return false;
        }
    }

    /**
     * Deletes all temporary files in the provided collection and returns the count removed.
     */
    public int deleteAllQuietly(Collection<Path> paths) {
        if (paths == null || paths.isEmpty()) {
            return 0;
        }
        int deleted = 0;
        for (Path path : paths) {
            if (deleteQuietly(path)) {
                deleted++;
            }
        }
        return deleted;
    }

    /**
     * Creates a scoped temporary file that is automatically deleted when closed.
     */
    public ScopedTempFile createTempFile(String prefix, String suffix) throws IOException {
        Path temp = Files.createTempFile(prefix, suffix);
        return new ScopedTempFile(temp, this);
    }

    public static final class ScopedTempFile implements AutoCloseable {

        private final Path path;
        private final TempFileCleanupHelper cleanupHelper;

        private ScopedTempFile(Path path, TempFileCleanupHelper cleanupHelper) {
            this.path = path;
            this.cleanupHelper = cleanupHelper;
        }

        public Path path() {
            return path;
        }

        @Override
        public void close() {
            cleanupHelper.deleteQuietly(path);
        }
    }
}
