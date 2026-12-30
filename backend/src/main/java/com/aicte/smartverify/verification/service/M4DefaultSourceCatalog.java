package com.aicte.smartverify.verification.service;

import com.aicte.smartverify.verification.entity.VerificationMethod;

import java.util.List;

/** Shared default verification sources used by both the M4 seeder and the full demo seeder. */
public final class M4DefaultSourceCatalog {

    public record SourceSeed(String name, VerificationMethod method, String allowedDomain) {}

    public static final List<SourceSeed> DEFAULT_SOURCES = List.of(
            new SourceSeed("AICTE Demo QR Registry", VerificationMethod.QR, "verify.example.gov.in"),
            new SourceSeed("State Fire Safety Portal", VerificationMethod.PORTAL, "firenoc.example.gov.in"),
            new SourceSeed("Manual Official Verification", VerificationMethod.MANUAL, null)
    );

    private M4DefaultSourceCatalog() {}
}
