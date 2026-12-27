package com.aicte.smartverify.document.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

@Service
public class LocalStorageService {

    private static final int BUFFER_SIZE = 8192;

    private final Path basePath;

    public LocalStorageService(@Value("${app.storage.local-dir:./uploads}") String localDir) {
        this.basePath = Paths.get(localDir).toAbsolutePath().normalize();
    }

    public StoredFile store(InputStream inputStream, String storageKey) {
        Path target = resolveSafePath(storageKey);
        try {
            Files.createDirectories(target.getParent());
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            long totalBytes = 0L;

            try (DigestInputStream digestIn = new DigestInputStream(inputStream, digest);
                 OutputStream out = Files.newOutputStream(target, StandardOpenOption.CREATE_NEW)) {
                byte[] buffer = new byte[BUFFER_SIZE];
                int read;
                while ((read = digestIn.read(buffer)) != -1) {
                    out.write(buffer, 0, read);
                    totalBytes += read;
                }
            }

            return new StoredFile(storageKey, totalBytes, digest.digest());
        } catch (IOException | NoSuchAlgorithmException | RuntimeException ex) {
            cleanupQuietly(target);
            throw new IllegalStateException("Failed to store file at key: " + storageKey, ex);
        }
    }

    public Path resolveSafePath(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) {
            throw new IllegalArgumentException("Storage key must not be blank");
        }
        if (storageKey.indexOf('\0') >= 0 || storageKey.contains("\\") || storageKey.contains("..")) {
            throw new IllegalArgumentException("Invalid storage key");
        }
        Path candidate = basePath.resolve(storageKey).normalize();
        if (!candidate.startsWith(basePath) || candidate.equals(basePath)) {
            throw new IllegalArgumentException("Invalid storage key");
        }
        return candidate;
    }

    public void deleteIfExists(String storageKey) {
        try {
            Files.deleteIfExists(resolveSafePath(storageKey));
        } catch (IOException ignored) {
            // Best-effort rollback cleanup
        }
    }

    private void cleanupQuietly(Path target) {
        try {
            Files.deleteIfExists(target);
        } catch (IOException ignored) {
            // Ignore cleanup failure when rethrowing primary error
        }
    }

    public record StoredFile(String storageKey, long fileSizeBytes, byte[] sha256Digest) {
    }
}
