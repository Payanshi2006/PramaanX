# Verification API (M4, Day 3)

Implements ZXing QR decoding, safe HTTPS domain allowlisting, basic PDF
digital signature detection stub, unsupported format handling, and persistent
verification history on top of M4 Day 2's entities and repositories.

Base path: `/api/verification`. Every response uses `ApiResponse`.

## Endpoints

| Method | Path | Success | Purpose |
|---|---|---|---|
| `POST` | `/api/verification/{documentId}` | `201` | Run check from JSON (`fileContentBase64` or `qrPayloadOverride`) |
| `POST` | `/api/verification/{documentId}/upload` | `201` | Run check from multipart `file` upload |
| `GET` | `/api/verification/{documentId}/history` | `200` | Full verification history for one document (newest first) |
| `GET` | `/api/verification/{documentId}/latest` | `200` | Latest verification attempt (`404` if none) |
| `GET` | `/api/verification/applications/{applicationId}/summary` | `200` | Counts grouped by `VerificationStatus` |
| `POST` | `/api/verification/{documentId}/stored` | `201` | Verify stored file (ownership checked) and log `VERIFICATION_RUN` to Audit |
| `GET` | `/api/verification/manual-review-queue` | `200` | Queue of pending/manual items (ADMIN, OFFICER) |
| `GET` | `/api/verification/sources` | `200` | List verification sources (`?active=true` optional; ADMIN, OFFICER) |
| `POST` | `/api/verification/sources` | `201` | Register an allowlisted verification source (ADMIN) |
| `PUT` | `/api/verification/sources/{id}` | `200` | Update a verification source (ADMIN) |
| `DELETE` | `/api/verification/sources/{id}` | `200` | Deactivate a verification source (ADMIN) |

See [supported-qr-types.md](./supported-qr-types.md) for QR image/payload support and warning behavior.

## Safety Guarantees

- Missing, tiny, blank or blurry QR images map to `MANUAL_REVIEW_REQUIRED`.
- Non-HTTPS URLs, embedded credentials, IP literals, localhost, non-443 ports,
  and non-allowlisted hosts are **blocked and never opened**.
- PDF signature detection is a stub (`/ByteRange`, `/Type /Sig`, PKCS#7/CAdES
  sub-filter markers). It never marks a document as cryptographically `VERIFIED`.
- Unsupported extensions (`.exe`, `.sh`, `.zip`, `.doc`, etc.) return
  `MANUAL_REVIEW_REQUIRED` cleanly instead of HTTP `500`.

## Required Maven Dependencies (`backend/pom.xml`)

Add these if not already present (coordinate with M1 to avoid merge conflicts):

```xml
<dependency>
    <groupId>com.google.zxing</groupId>
    <artifactId>core</artifactId>
    <version>3.5.3</version>
</dependency>
<dependency>
    <groupId>com.google.zxing</groupId>
    <artifactId>javase</artifactId>
    <version>3.5.3</version>
</dependency>
```

## Day 1 -> Day 2 Package Sync Note

Day 1 placed `VerificationStatus.java` under `com.pramaanx.verification.entity`.
Day 2's `VerificationRecord.java` and `VerificationRecordRepository.java` import
`com.aicte.smartverify.verification.entity.VerificationStatus`. Confirm that
`backend/src/main/java/com/aicte/smartverify/verification/entity/VerificationStatus.java`
already exists in your team's repository before running `mvn test`.
