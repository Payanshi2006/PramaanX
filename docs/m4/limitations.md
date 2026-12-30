# Verification & Compliance Limitations (M4, Day 7)

This document records the security hardening checks verified on Day 7 and the
current prototype boundaries of the Verification and Compliance modules.

## Verified Security & Edge-Case Guarantees

1. **Expired & boundary dates (`ExpiryDateCheckerTest`)**
   - Documents expiring yesterday fail mandatory rules (`NON_COMPLIANT`) and route optional rules to `MANUAL_REVIEW_REQUIRED`.
   - Documents expiring today remain valid (`COMPLIANT`) with an expiry warning (`expires today`).
   - Leap-year dates (e.g., `2028-02-29`) and 30-day warning boundaries are evaluated deterministically in `Asia/Kolkata`.
2. **Missing required documents (`RequiredDocumentCheckTest`)**
   - Missing mandatory documents yield `NON_COMPLIANT`; missing optional documents yield `NOT_APPLICABLE`.
   - Document type matching is case-insensitive and collapses extra spaces to underscores.
3. **QR URL safety (`SafeUrlAllowlistCheckerTest`, `VerificationEdgeCasesTest`)**
   - Only `https://` URLs matching an active `VerificationSource.allowedDomain` on port 443 (or default) are accepted.
   - `http://`, `ftp://`, `javascript:`, `data:`, `file:`, `vbscript:`, embedded credentials, IPv4/IPv6 literals, `localhost`, `.local`, lookalike subdomains, control characters, and payloads > 2048 characters are blocked without opening the URL.
4. **Unreadable QR images & unsupported formats (`QrReaderServiceTest`, `SignatureCheckServiceTest`, `UnsupportedFormatHandlerTest`)**
   - Blank white/black, tiny (< 40 px), low-contrast, blurry, corrupted, and empty inputs route safely to `MANUAL_REVIEW_REQUIRED` (no HTTP 500).
   - Executable, script, archive, Office, and spoofed-extension files are rejected to `MANUAL_REVIEW_REQUIRED`.
5. **Unavailable sources never count as verified (`VerificationGateTest`)**
   - Every non-`VERIFIED` status (`SOURCE_UNAVAILABLE`, `VERIFICATION_PENDING`, `MISMATCH_DETECTED`, `EXPIRED`, `MANUAL_REVIEW_REQUIRED`) blocks an automatic `COMPLIANT` pass.
   - Records from deactivated verification sources and records created before a document's latest re-upload never confirm the document.
6. **Empty rule sets & duplicate prevention (`ComplianceEvaluationEdgeCasesTest`, `ComplianceRuleServiceTest`)**
   - Evaluating an application with zero active rules raises a clear error (`400`) instead of silently returning `COMPLIANT`.
   - Duplicate rule codes are rejected on both create and update regardless of case or surrounding whitespace.

## Known Prototype Limitations

- **No outbound government portal calls:** The backend never opens QR URLs or calls external AICTE/Fire Safety portals (SSRF protection). Matched QR URLs stop at `VERIFICATION_PENDING`.
- **PDF digital signature verification is a marker stub:** `SignatureCheckService` detects `/Type /Sig`, `/ByteRange`, and common subfilters (`adbe.pkcs7.detached`, `ETSI.CAdES.detached`, etc.) but does **not** perform cryptographic certificate chain or revocation validation. All PDF signature checks route to `MANUAL_REVIEW_REQUIRED`.
- **QR decoding supports PNG/JPEG only:** Embedded QR codes inside PDFs are not rasterized automatically; officials must review PDFs manually or upload an image extract.
- **No external category field on applications:** The UI evaluates compliance using category `EOA` by default.
- **Advisory outcomes only:** Neither compliance scores nor verification statuses constitute final approval or rejection; authorised officials record the final decision.
