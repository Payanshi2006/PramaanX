package com.aicte.smartverify.document.service;

import com.aicte.smartverify.document.entity.DocumentType;
import com.aicte.smartverify.document.exception.DocumentValidationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class FileValidationService {

    private static final long DEFAULT_MAX_SIZE_BYTES = 10L * 1024 * 1024;
    private static final int SIGNATURE_READ_BYTES = 8;

    private static final Map<String, Set<String>> MIME_TO_EXTENSIONS = Map.of(
            "application/pdf", Set.of("pdf"),
            "image/jpeg", Set.of("jpg", "jpeg"),
            "image/png", Set.of("png")
    );

    public ValidatedFile validate(MultipartFile file, DocumentType documentType) {
        if (file == null || file.isEmpty()) {
            throw new DocumentValidationException(HttpStatus.BAD_REQUEST, "Uploaded file must not be empty");
        }

        long maxSizeBytes = documentType.getMaxSizeBytes() != null
                ? documentType.getMaxSizeBytes()
                : DEFAULT_MAX_SIZE_BYTES;
        if (file.getSize() > maxSizeBytes) {
            throw new DocumentValidationException(
                    HttpStatus.valueOf(413),
                    "File size exceeds maximum allowed limit of " + maxSizeBytes + " bytes"
            );
        }

        String extension = extractLowercaseExtension(file.getOriginalFilename());
        String detectedMimeType = detectMimeTypeFromSignature(file);
        if (detectedMimeType == null) {
            throw new DocumentValidationException(
                    HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                    "Unsupported file signature; only PDF, JPG, and PNG files are allowed"
            );
        }

        Set<String> expectedExtensions = MIME_TO_EXTENSIONS.getOrDefault(detectedMimeType, Set.of());
        if (extension.isEmpty() || !expectedExtensions.contains(extension)) {
            throw new DocumentValidationException(
                    HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                    "File extension does not match detected content type " + detectedMimeType
            );
        }

        Set<String> allowedMimes = parseAllowedMimeTypes(documentType.getAllowedMimeTypes());
        if (!allowedMimes.contains(detectedMimeType)) {
            throw new DocumentValidationException(
                    HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                    "Content type " + detectedMimeType + " is not allowed for document type " + documentType.getCode()
            );
        }

        return new ValidatedFile(detectedMimeType, file.getSize());
    }

    private String detectMimeTypeFromSignature(MultipartFile file) {
        byte[] header = new byte[SIGNATURE_READ_BYTES];
        int bytesRead;
        try (InputStream inputStream = file.getInputStream()) {
            bytesRead = inputStream.readNBytes(header, 0, SIGNATURE_READ_BYTES);
        } catch (IOException ex) {
            throw new DocumentValidationException(HttpStatus.BAD_REQUEST, "Unable to read uploaded file bytes");
        }

        if (isDisguisedExecutableOrMarkup(header, bytesRead)) {
            throw new DocumentValidationException(
                    HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                    "Blocked unsafe file signature; executable or HTML/script content is not allowed"
            );
        }

        return detectMimeTypeFromMagicBytes(header, bytesRead);
    }

    /** Detects a supported MIME type purely from leading magic bytes. */
    public String detectMimeTypeFromMagicBytes(byte[] header, int bytesRead) {
        if (header == null || bytesRead <= 0) {
            return null;
        }
        if (isPdf(header, bytesRead)) {
            return "application/pdf";
        }
        if (isJpeg(header, bytesRead)) {
            return "image/jpeg";
        }
        if (isPng(header, bytesRead)) {
            return "image/png";
        }
        return null;
    }

    private boolean isDisguisedExecutableOrMarkup(byte[] b, int len) {
        boolean peExecutable = len >= 2 && b[0] == 0x4D && b[1] == 0x5A; // MZ
        boolean elfBinary = len >= 4 && b[0] == 0x7F && b[1] == 0x45 && b[2] == 0x4C && b[3] == 0x46; // .ELF
        boolean htmlOrXml = len >= 2 && b[0] == '<'
                && (b[1] == '!' || b[1] == '?' || b[1] == 'h' || b[1] == 'H' || b[1] == 's' || b[1] == 'S');
        return peExecutable || elfBinary || htmlOrXml;
    }

    private boolean isPdf(byte[] b, int len) {
        return len >= 5
                && b[0] == 0x25 // %
                && b[1] == 0x50 // P
                && b[2] == 0x44 // D
                && b[3] == 0x46 // F
                && b[4] == 0x2D; // -
    }

    private boolean isJpeg(byte[] b, int len) {
        return len >= 3
                && (b[0] & 0xFF) == 0xFF
                && (b[1] & 0xFF) == 0xD8
                && (b[2] & 0xFF) == 0xFF;
    }

    private boolean isPng(byte[] b, int len) {
        return len >= 8
                && (b[0] & 0xFF) == 0x89
                && b[1] == 0x50
                && b[2] == 0x4E
                && b[3] == 0x47
                && b[4] == 0x0D
                && b[5] == 0x0A
                && b[6] == 0x1A
                && b[7] == 0x0A;
    }

    private String extractLowercaseExtension(String filename) {
        if (filename == null) {
            return "";
        }
        String leaf = filename.replace('\\', '/');
        int slashIdx = leaf.lastIndexOf('/');
        if (slashIdx >= 0) {
            leaf = leaf.substring(slashIdx + 1);
        }
        int dotIdx = leaf.lastIndexOf('.');
        if (dotIdx < 0 || dotIdx == leaf.length() - 1) {
            return "";
        }
        return leaf.substring(dotIdx + 1).toLowerCase(Locale.ROOT);
    }

    private Set<String> parseAllowedMimeTypes(String csv) {
        if (csv == null || csv.isBlank()) {
            return MIME_TO_EXTENSIONS.keySet();
        }
        return Arrays.stream(csv.split(","))
                .map(String::trim)
                .map(s -> s.toLowerCase(Locale.ROOT))
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toSet());
    }

    public record ValidatedFile(String mimeType, long fileSizeBytes) {
    }
}
