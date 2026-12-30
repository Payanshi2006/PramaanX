# M4 Day 9 Test Result Summary

Verified on `2026-12-30` after completing Day 7 hardening, Day 8 demo/seeding
and queue optimization, and Day 9 bug fixes and enum-parity checks.

## Summary

| Suite | Command | Total | Passed | Failed | Errors | Skipped |
|---|---|---:|---:|---:|---:|---:|
| Backend M4 (`compliance` + `verification`) | `mvn -f backend/pom.xml -o test -Dtest="com.aicte.smartverify.compliance.**,com.aicte.smartverify.verification.**"` | 198 | 198 | 0 | 0 | 0 |
| Frontend (`node --test`) | `npm --prefix frontend test` | 65 | 65 | 0 | 0 | 0 |

## Key Coverage Verified

- **Compliance rules & evaluation:** `ComplianceEntityTest`, `ComplianceControllerTest`,
  `ComplianceRuleControllerTest`, `ComplianceRuleServiceTest`, `ComplianceRuleValidatorTest`,
  `ComplianceOverrideServiceTest`, `ComplianceFlowIntegrationTest`, `ExpiryDateCheckerTest`,
  `RequiredDocumentCheckTest`, `VerificationGateTest`, `ComplianceEvaluationEdgeCasesTest`,
  `ComplianceRuleSeederTest`, `DemoPackChecklistTest`.
- **Verification & QR safety:** `VerificationControllerTest`, `VerificationRecordTest`,
  `VerificationSourceTest`, `VerificationServiceTest`, `VerificationSourceServiceTest`,
  `StoredDocumentVerificationServiceTest`, `QrReaderServiceTest`, `QrHeadlessLinuxCompatibilityTest`,
  `SafeUrlAllowlistCheckerTest`, `SignatureCheckServiceTest`, `UnsupportedFormatHandlerTest`,
  `VerificationEdgeCasesTest`, `VerificationSourceSeederTest`, `ManualReviewQueueServiceTest`.
- **UI badge & enum parity:** `day6ComplianceVerification.test.js`, `day8StatusBadges.test.js`,
  `day9EnumParity.test.js`.

## Day 9 Bug Fixes Covered

1. Multi-document expiry check in `ComplianceEvaluationService` preserves the
   expiring-soon `WARNING:` reason and document ID without duplicating the
   `(source verification not yet run)` suffix.
2. `QrReaderService` flattens transparent ARGB QR images onto a white canvas
   before decoding and explicitly rejects blank/whitespace QR payloads.
3. `SafeUrlAllowlistChecker` strips trailing dots safely and blocks malformed
   consecutive-dot hostnames (`verify.aicte-india.org...`).
4. `CompliancePanel.jsx` displays `Showing N filtered item(s)` when a status
   filter is active instead of misleading zeroed status totals.
