package com.aicte.smartverify.verification.service;

import com.aicte.smartverify.verification.dto.SignatureCheckResult;
import com.aicte.smartverify.verification.dto.SignatureCheckResult.SignatureOutcome;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

/**
 * Day 3 stub for PDF digital signature detection.
 * Scans for signature markers without claiming cryptographic verification.
 */
@Service
public class SignatureCheckService {

    private static final List<String> SUBFILTERS = List.of(
            "adbe.pkcs7.detached", "adbe.pkcs7.sha1", "ETSI.CAdES.detached", "ETSI.RFC3161");

    public SignatureCheckResult checkSignature(byte[] content, String fileName) {
        if (content == null || content.length == 0) {
            return SignatureCheckResult.of(SignatureOutcome.EMPTY_INPUT, false, null,
                    "No document bytes provided for signature check");
        }
        boolean isPdf = (content.length >= 5 && new String(content, 0, 5, StandardCharsets.US_ASCII).equals("%PDF-"))
                || (fileName != null && fileName.toLowerCase(Locale.ROOT).endsWith(".pdf"));
        if (!isPdf) {
            return SignatureCheckResult.of(SignatureOutcome.UNSUPPORTED_FORMAT, false, null,
                    "Digital signature check is only supported for PDF files");
        }

        String text = new String(content, StandardCharsets.ISO_8859_1);
        if (!text.contains("/ByteRange") && !text.contains("/Type /Sig") && !text.contains("/Type/Sig")) {
            return SignatureCheckResult.of(SignatureOutcome.NO_SIGNATURE, false, null,
                    "No digital signature marker found in PDF");
        }
        String subFilter = SUBFILTERS.stream().filter(text::contains).findFirst().orElse("UNKNOWN_SUBFILTER");
        return SignatureCheckResult.of(SignatureOutcome.SIGNATURE_DETECTED_UNVERIFIED, true, subFilter,
                "PDF signature marker detected (" + subFilter + "); trust-chain check stubbed — manual review required");
    }
}
