package com.aicte.smartverify.verification.service;

import com.aicte.smartverify.verification.dto.QrReadResult;
import com.aicte.smartverify.verification.dto.QrReadResult.QrReadStatus;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/** Confirms ZXing decodes all synthetic M4 sample images in headless AWT mode (Linux/Docker safe). */
class QrHeadlessLinuxCompatibilityTest {

    private final QrReaderService reader = new QrReaderService(new QrImageQualityHelper());

    private Path sampleDir() {
        Path direct = Path.of("sample-data/m4");
        return Files.isDirectory(direct) ? direct : Path.of("../sample-data/m4");
    }

    @Test
    void decodesValidAndInvalidQrFixturesInHeadlessMode() throws Exception {
        String previous = System.getProperty("java.awt.headless");
        System.setProperty("java.awt.headless", "true");
        try {
            Path dir = sampleDir();

            QrReadResult valid = reader.readFromBytes(Files.readAllBytes(dir.resolve("valid-qr-aicte.png")));
            assertThat(valid.isFound()).isTrue();
            assertThat(valid.getRawContent()).isEqualTo("https://verify.example.gov.in/cert/EOA-2026-001");

            QrReadResult untrusted = reader.readFromBytes(Files.readAllBytes(dir.resolve("invalid-qr-untrusted.png")));
            assertThat(untrusted.isFound()).isTrue();
            assertThat(untrusted.getRawContent()).startsWith("https://untrusted.evil.test/");

            QrReadResult unsafe = reader.readFromBytes(Files.readAllBytes(dir.resolve("invalid-qr-unsafe-scheme.png")));
            assertThat(unsafe.isFound()).isTrue();
            assertThat(unsafe.getRawContent()).isEqualTo("javascript:alert(1)");

            QrReadResult blurry = reader.readFromBytes(Files.readAllBytes(dir.resolve("blurry-qr-sample.png")));
            assertThat(blurry.isFound()).isFalse();
            assertThat(blurry.getStatus()).isEqualTo(QrReadStatus.BLURRY_OR_UNREADABLE);
        } finally {
            if (previous == null) {
                System.clearProperty("java.awt.headless");
            } else {
                System.setProperty("java.awt.headless", previous);
            }
        }
    }
}
