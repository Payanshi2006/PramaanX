package com.aicte.smartverify.verification.service;

import com.aicte.smartverify.verification.service.UnsupportedFormatHandler.FormatKind;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class UnsupportedFormatHandlerTest {

    private final UnsupportedFormatHandler handler = new UnsupportedFormatHandler();

    @Test
    void classifiesPdfPngJpegAndBlocksUnsafeFiles() {
        byte[] pdf = "%PDF-1.7".getBytes(StandardCharsets.US_ASCII);
        byte[] png = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
        byte[] jpg = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};

        assertThat(handler.classify("a.pdf", "application/pdf", pdf)).isEqualTo(FormatKind.PDF_DOCUMENT);
        assertThat(handler.classify("a.png", "image/png", png)).isEqualTo(FormatKind.IMAGE_QR_SUPPORTED);
        assertThat(handler.classify("a.jpg", "image/jpeg", jpg)).isEqualTo(FormatKind.IMAGE_QR_SUPPORTED);
        assertThat(handler.classify("x.exe", "application/octet-stream", pdf)).isEqualTo(FormatKind.UNSUPPORTED);
        assertThat(handler.classify("x.sh", "text/x-sh", pdf)).isEqualTo(FormatKind.UNSUPPORTED);
        assertThat(handler.classify("x.zip", "application/zip", pdf)).isEqualTo(FormatKind.UNSUPPORTED);
        assertThat(handler.classify("x.docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", pdf))
                .isEqualTo(FormatKind.UNSUPPORTED);
        assertThat(handler.classify("x.bat", "text/plain", pdf)).isEqualTo(FormatKind.UNSUPPORTED);
        assertThat(handler.classify("x.js", "application/javascript", pdf)).isEqualTo(FormatKind.UNSUPPORTED);
        assertThat(handler.classify("spoof.pdf", "application/pdf", "not-a-pdf".getBytes(StandardCharsets.UTF_8)))
                .isEqualTo(FormatKind.UNSUPPORTED);
    }
}
