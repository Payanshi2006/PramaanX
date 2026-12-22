package com.aicte.smartverify.verification.entity;

/**
 * The mechanism used to check a document against an authorised source.
 * Stored as text in {@code verification_sources.source_type} and
 * {@code verification_records.method}.
 */
public enum VerificationMethod {

    /** QR code printed on the document (read with ZXing). */
    QR,

    /** Digital signature embedded in the document. */
    DIGITAL_SIGNATURE,

    /** Official API of the issuing authority. */
    API,

    /** Official web portal of the issuing authority. */
    PORTAL,

    /** A person confirms the document with the issuing authority. */
    MANUAL;

    /** True when the system can run the check without a person. */
    public boolean isAutomated() {
        return this == QR || this == DIGITAL_SIGNATURE || this == API;
    }

    /** True when a person must carry out or confirm the check. */
    public boolean requiresHumanAction() {
        return !isAutomated();
    }
}
