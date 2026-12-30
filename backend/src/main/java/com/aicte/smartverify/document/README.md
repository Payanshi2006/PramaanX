# Document Module (Owner: M2)

Handles multipart document uploads, file validation, local storage management, document type cataloguing, and upload metadata persistence for AICTE SmartVerify (PramaanX).

## Packages

`controller` / `service` / `repository` / `entity` / `dto`

## Core Responsibilities

1. **Document Type Catalog (`document_types`):** Defines accepted `code` values (matching M4 `compliance_rules.required_document_type`), allowed MIME types, and size limits.
2. **Upload & Validation:** Restricts uploads to validated `PDF`, `JPG`, and `PNG` files, prevents path traversal via UUID-based storage keys, and streams upload bytes to compute the 32-byte `SHA-256` digest (`BINARY(32)`) and exact byte count for M3 duplicate detection.
3. **Lifecycle Tracking (`DocumentStatus`):** Tracks each document from `UPLOADED` through `PROCESSING` and `EXTRACTED` (or `FAILED` / `ARCHIVED`).

## Statuses

| Status | Meaning |
| --- | --- |
| `UPLOADED` | File passed validation, saved to storage, and persisted in `documents` |
| `PROCESSING` | Text/OCR extraction is currently running |
| `EXTRACTED` | Extraction completed and output is saved in `extracted_data` |
| `FAILED` | File validation, storage, or extraction failed |
| `ARCHIVED` | Superseded or soft-archived document record |

## Schema & Contracts

- DDL drafts: `src/main/resources/db/schema/document_types.sql` and `src/main/resources/db/schema/documents.sql`
- Upload API specification: [document-upload-api.md](../../../../../../../../docs/m2/document-upload-api.md)
- Supported file types & size limits: [supported-file-types.md](../../../../../../../../docs/m2/supported-file-types.md)
- Extraction handoff: [extraction/README.md](../extraction/README.md)

## Principles

- Never trust client-supplied filenames or `Content-Type` headers alone; generate safe UUID storage names and verify file signatures.
- Never expose raw filesystem paths in public API responses.
- Keep timestamp columns in UTC and use `EnumType.STRING` for `DocumentStatus`.
- Inline `/preview` and `/download` endpoints set `X-Content-Type-Options: nosniff`, `Cache-Control: no-store`, and sanitized filenames.
