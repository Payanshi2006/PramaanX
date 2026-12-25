package com.aicte.smartverify.verification.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Result from the basic PDF digital signature check stub. */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SignatureCheckResult {

    public enum SignatureOutcome {
        SIGNATURE_DETECTED_UNVERIFIED, NO_SIGNATURE, UNSUPPORTED_FORMAT, EMPTY_INPUT
    }

    private SignatureOutcome outcome;
    private boolean signatureMarkerFound;
    private String subFilter;
    private boolean cryptographicallyVerified;
    private String summary;

    public static SignatureCheckResult of(SignatureOutcome outcome, boolean found, String subFilter, String summary) {
        return SignatureCheckResult.builder()
                .outcome(outcome).signatureMarkerFound(found).subFilter(subFilter)
                .cryptographicallyVerified(false).summary(summary).build();
    }
}
