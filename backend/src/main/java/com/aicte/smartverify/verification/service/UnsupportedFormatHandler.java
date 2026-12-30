package com.aicte.smartverify.verification.service;

import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Set;

/** Classifies uploaded files by extension and magic bytes; blocks unsafe/unsupported types. */
@Component
public class UnsupportedFormatHandler {

    public enum FormatKind {
        IMAGE_QR_SUPPORTED, PDF_DOCUMENT, UNSUPPORTED
    }

    private static final Set<String> IMAGE_EXTS = Set.of(".png", ".jpg", ".jpeg");
    private static final Set<String> BLOCKED_EXTS = Set.of(
            ".exe", ".sh", ".bat", ".cmd", ".js", ".zip", ".rar", ".7z", ".doc", ".docx", ".xls", ".xlsx");

    public FormatKind classify(String fileName, String contentType, byte[] data) {
        String name = fileName == null ? "" : fileName.trim().toLowerCase(Locale.ROOT);
        String mime = contentType == null ? "" : contentType.trim().toLowerCase(Locale.ROOT);

        if (BLOCKED_EXTS.stream().anyMatch(name::endsWith)) {
            return FormatKind.UNSUPPORTED;
        }
        if (data != null && data.length >= 5
                && data[0] == '%' && data[1] == 'P' && data[2] == 'D' && data[3] == 'F' && data[4] == '-') {
            return FormatKind.PDF_DOCUMENT;
        }
        if (data != null && data.length >= 8
                && (data[0] & 0xFF) == 0x89 && data[1] == 'P' && data[2] == 'N' && data[3] == 'G') {
            return FormatKind.IMAGE_QR_SUPPORTED;
        }
        if (data != null && data.length >= 3
                && (data[0] & 0xFF) == 0xFF && (data[1] & 0xFF) == 0xD8 && (data[2] & 0xFF) == 0xFF) {
            return FormatKind.IMAGE_QR_SUPPORTED;
        }
        if (data == null || data.length == 0) {
            if (name.endsWith(".pdf") || "application/pdf".equals(mime)) {
                return FormatKind.PDF_DOCUMENT;
            }
            if (IMAGE_EXTS.stream().anyMatch(name::endsWith)
                    || mime.startsWith("image/jpeg")
                    || "image/png".equals(mime)) {
                return FormatKind.IMAGE_QR_SUPPORTED;
            }
        }
        return FormatKind.UNSUPPORTED;
    }

    public String describeUnsupported(String fileName, String contentType) {
        String label = (fileName == null || fileName.isBlank()) ? "uploaded file" : fileName.trim();
        return "Unsupported format (" + label + ", " + contentType
                + "). Only PDF, PNG, JPG and JPEG are supported — routed to manual review.";
    }
}
