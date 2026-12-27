package com.aicte.smartverify.document;

import com.aicte.smartverify.document.entity.DocumentType;
import com.aicte.smartverify.document.exception.DocumentValidationException;
import com.aicte.smartverify.document.service.FileValidationService;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FileValidationServiceTest {

    private final FileValidationService validator = new FileValidationService();

    private DocumentType defaultDocType() {
        return DocumentType.builder()
                .code("FIRE_NOC")
                .name("Fire NOC")
                .allowedMimeTypes("application/pdf,image/jpeg,image/png")
                .maxSizeBytes(10L * 1024 * 1024)
                .build();
    }

    @Test
    void acceptsValidPdfSignatureAndExtension() {
        byte[] pdfBytes = "%PDF-1.7\n%sample".getBytes(StandardCharsets.US_ASCII);
        MockMultipartFile file = new MockMultipartFile("file", "fire_noc.pdf", "application/pdf", pdfBytes);

        FileValidationService.ValidatedFile result = validator.validate(file, defaultDocType());

        assertEquals("application/pdf", result.mimeType());
        assertEquals(pdfBytes.length, result.fileSizeBytes());
    }

    @Test
    void acceptsValidJpegAndPngSignatures() {
        byte[] jpegBytes = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00, 0x10};
        MockMultipartFile jpeg = new MockMultipartFile("file", "photo.JPG", "image/jpeg", jpegBytes);
        assertEquals("image/jpeg", validator.validate(jpeg, defaultDocType()).mimeType());

        byte[] pngBytes = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00};
        MockMultipartFile png = new MockMultipartFile("file", "scan.png", "image/png", pngBytes);
        assertEquals("image/png", validator.validate(png, defaultDocType()).mimeType());
    }

    @Test
    void rejectsEmptyFileWithBadRequest() {
        MockMultipartFile empty = new MockMultipartFile("file", "empty.pdf", "application/pdf", new byte[0]);

        DocumentValidationException ex = assertThrows(
                DocumentValidationException.class,
                () -> validator.validate(empty, defaultDocType())
        );
        assertEquals(400, ex.getStatus().value());
    }

    @Test
    void rejectsOversizedFileWith413() {
        DocumentType smallLimit = defaultDocType();
        smallLimit.setMaxSizeBytes(8L);
        byte[] pdfBytes = "%PDF-1.7\ncontent-over-8-bytes".getBytes(StandardCharsets.US_ASCII);
        MockMultipartFile file = new MockMultipartFile("file", "big.pdf", "application/pdf", pdfBytes);

        DocumentValidationException ex = assertThrows(
                DocumentValidationException.class,
                () -> validator.validate(file, smallLimit)
        );
        assertEquals(413, ex.getStatus().value());
    }

    @Test
    void rejectsSpoofedPdfContentWith415() {
        byte[] textBytes = "not really a pdf".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile spoofed = new MockMultipartFile("file", "fake.pdf", "application/pdf", textBytes);

        DocumentValidationException ex = assertThrows(
                DocumentValidationException.class,
                () -> validator.validate(spoofed, defaultDocType())
        );
        assertEquals(415, ex.getStatus().value());
    }

    @Test
    void rejectsMismatchedExtensionWith415() {
        byte[] pdfBytes = "%PDF-1.7\n%sample".getBytes(StandardCharsets.US_ASCII);
        MockMultipartFile mismatched = new MockMultipartFile("file", "renamed.png", "image/png", pdfBytes);

        DocumentValidationException ex = assertThrows(
                DocumentValidationException.class,
                () -> validator.validate(mismatched, defaultDocType())
        );
        assertEquals(415, ex.getStatus().value());
    }

    @Test
    void rejectsDisguisedExecutableAndHtmlPayloadsWith415() {
        byte[] exeBytes = new byte[]{0x4D, 0x5A, 0x00, 0x00, 0x00, 0x00};
        MockMultipartFile exe = new MockMultipartFile("file", "payload.pdf", "application/pdf", exeBytes);
        DocumentValidationException exeEx = assertThrows(
                DocumentValidationException.class,
                () -> validator.validate(exe, defaultDocType())
        );
        assertEquals(415, exeEx.getStatus().value());

        byte[] htmlBytes = "<html><body>evil</body></html>".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile html = new MockMultipartFile("file", "page.pdf", "application/pdf", htmlBytes);
        DocumentValidationException htmlEx = assertThrows(
                DocumentValidationException.class,
                () -> validator.validate(html, defaultDocType())
        );
        assertEquals(415, htmlEx.getStatus().value());
    }

    @Test
    void detectsSupportedMagicBytesAndRejectsTruncatedHeaders() {
        byte[] pdfHeader = "%PDF-1.4".getBytes(StandardCharsets.US_ASCII);
        assertEquals("application/pdf", validator.detectMimeTypeFromMagicBytes(pdfHeader, pdfHeader.length));
        assertEquals(null, validator.detectMimeTypeFromMagicBytes(new byte[]{0x25, 0x50}, 2));
    }

    @Test
    void rejectsFileStrictlyOver10MbWith413AndAllowsExactLimit() {
        int tenMb = 10 * 1024 * 1024;
        byte[] exactLimitBytes = new byte[tenMb];
        byte[] header = "%PDF-1.7\n".getBytes(StandardCharsets.US_ASCII);
        System.arraycopy(header, 0, exactLimitBytes, 0, header.length);
        MockMultipartFile exactLimit = new MockMultipartFile("file", "exact-10mb.pdf", "application/pdf", exactLimitBytes);
        assertEquals(tenMb, validator.validate(exactLimit, defaultDocType()).fileSizeBytes());

        byte[] overLimitBytes = new byte[tenMb + 1];
        System.arraycopy(header, 0, overLimitBytes, 0, header.length);
        MockMultipartFile overLimit = new MockMultipartFile("file", "over-10mb.pdf", "application/pdf", overLimitBytes);
        DocumentValidationException ex = assertThrows(
                DocumentValidationException.class,
                () -> validator.validate(overLimit, defaultDocType())
        );
        assertEquals(413, ex.getStatus().value());
    }

    @Test
    void rejectsExeAndShellScriptUploadsWith415() {
        byte[] exeBytes = new byte[]{0x4D, 0x5A, (byte) 0x90, 0x00, 0x03, 0x00};
        MockMultipartFile exeFile = new MockMultipartFile("file", "installer.exe", "application/octet-stream", exeBytes);
        DocumentValidationException exeEx = assertThrows(
                DocumentValidationException.class,
                () -> validator.validate(exeFile, defaultDocType())
        );
        assertEquals(415, exeEx.getStatus().value());

        byte[] shellBytes = "#!/bin/bash\nrm -rf /\n".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile shFile = new MockMultipartFile("file", "deploy.sh", "text/x-shellscript", shellBytes);
        DocumentValidationException shEx = assertThrows(
                DocumentValidationException.class,
                () -> validator.validate(shFile, defaultDocType())
        );
        assertEquals(415, shEx.getStatus().value());

        // Even a valid PDF magic header renamed to .sh must be rejected.
        byte[] renamedShBytes = "%PDF-1.7\n%sample".getBytes(StandardCharsets.US_ASCII);
        MockMultipartFile renamedSh = new MockMultipartFile("file", "script.sh", "application/pdf", renamedShBytes);
        DocumentValidationException renamedEx = assertThrows(
                DocumentValidationException.class,
                () -> validator.validate(renamedSh, defaultDocType())
        );
        assertEquals(415, renamedEx.getStatus().value());
    }
}
