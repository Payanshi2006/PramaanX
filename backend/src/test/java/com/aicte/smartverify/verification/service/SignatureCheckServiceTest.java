package com.aicte.smartverify.verification.service;

import com.aicte.smartverify.verification.dto.SignatureCheckResult;
import com.aicte.smartverify.verification.dto.SignatureCheckResult.SignatureOutcome;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class SignatureCheckServiceTest {

    private final SignatureCheckService service = new SignatureCheckService();

    @Test
    void detectsSignatureMarkerWithoutMarkingVerified() {
        byte[] pdf = "%PDF-1.7 << /Type /Sig /SubFilter /adbe.pkcs7.detached /ByteRange [0 1 2 3] >>"
                .getBytes(StandardCharsets.ISO_8859_1);
        SignatureCheckResult result = service.checkSignature(pdf, "noc.pdf");

        assertThat(result.getOutcome()).isEqualTo(SignatureOutcome.SIGNATURE_DETECTED_UNVERIFIED);
        assertThat(result.getSubFilter()).isEqualTo("adbe.pkcs7.detached");
        assertThat(result.isCryptographicallyVerified()).isFalse();
    }

    @Test
    void handlesUnsignedPdfAndNonPdf() {
        byte[] plain = "%PDF-1.4 << /Type /Catalog >>".getBytes(StandardCharsets.ISO_8859_1);
        byte[] png = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};

        assertThat(service.checkSignature(plain, "plain.pdf").getOutcome()).isEqualTo(SignatureOutcome.NO_SIGNATURE);
        assertThat(service.checkSignature(png, "scan.png").getOutcome()).isEqualTo(SignatureOutcome.UNSUPPORTED_FORMAT);
        assertThat(service.checkSignature(new byte[0], "empty.pdf").getOutcome()).isEqualTo(SignatureOutcome.EMPTY_INPUT);
    }

    @Test
    void handlesUnsupportedExtensionsNullInputAndUnknownSubfilter() {
        byte[] unknownSig = "%PDF-1.7 << /Type/Sig /ByteRange [0 2 4 6] >>"
                .getBytes(StandardCharsets.ISO_8859_1);
        SignatureCheckResult unknownResult = service.checkSignature(unknownSig, "cert.pdf");
        assertThat(unknownResult.getOutcome()).isEqualTo(SignatureOutcome.SIGNATURE_DETECTED_UNVERIFIED);
        assertThat(unknownResult.getSubFilter()).isEqualTo("UNKNOWN_SUBFILTER");
        assertThat(unknownResult.isCryptographicallyVerified()).isFalse();

        byte[] cades = "%PDF-1.7 << /Type /Sig /SubFilter /ETSI.CAdES.detached >>"
                .getBytes(StandardCharsets.ISO_8859_1);
        assertThat(service.checkSignature(cades, "cades.pdf").getSubFilter()).isEqualTo("ETSI.CAdES.detached");

        byte[] script = "#!/bin/sh\necho fake".getBytes(StandardCharsets.UTF_8);
        assertThat(service.checkSignature(script, "fake.sh").getOutcome()).isEqualTo(SignatureOutcome.UNSUPPORTED_FORMAT);
        assertThat(service.checkSignature(null, "missing.pdf").getOutcome()).isEqualTo(SignatureOutcome.EMPTY_INPUT);
    }
}
