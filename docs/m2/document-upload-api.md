# Document Upload & Extraction API Specification (Owner: M2)

> **Status:** Day 1 planned contract. Follows the shared `ApiResponse<T>` envelope and JWT rules in [api-contract.md](../api-contract.md).

## Authentication & Authorization

- All `/api/documents/**` endpoints require `Authorization: Bearer <jwt_token>`.
- Institution users may upload and view documents belonging to their own institution only.
- Reviewers / Admins may view documents assigned for review.

---

## Endpoints

### 1. Upload Document
- **Method & Path:** `POST /api/documents/upload`
- **Content-Type:** `multipart/form-data`
- **Form Parts:**
  - `file` *(required, binary)* — Supported types: `application/pdf`, `image/jpeg`, `image/png`. Max size: `10 MB` (`10485760` bytes).
  - `applicationId` *(required, number)* — Target application ID.
  - `documentTypeCode` *(required, string)* — Code from `document_types.code` (e.g., `FIRE_NOC`, `AFFILIATION_LETTER`).

- **Validation & Storage Rules:**
  1. Reject empty files, disallowed extensions, or mismatched magic bytes (`415 Unsupported Media Type` / `400 Bad Request`).
  2. Reject payloads exceeding `document_types.max_size_bytes` (`413 Payload Too Large`).
  3. Generate a safe UUID `storage_key` (never persist or execute client filenames as paths).
  4. Stream bytes through `MessageDigest` (`SHA-256`) while writing to storage; discard partial files on error.
  5. Do **not** return `storageKey` or `sha256Digest` in API responses.

- **Response (`201 Created`):**
  ```json
  {
    "success": true,
    "message": "Document uploaded successfully",
    "data": {
      "id": 101,
      "applicationId": 12,
      "documentTypeCode": "FIRE_NOC",
      "originalFilename": "fire_noc_2026.pdf",
      "mimeType": "application/pdf",
      "fileSizeBytes": 248192,
      "status": "UPLOADED",
      "currentVersion": 1,
      "createdAt": "2026-12-21T10:15:30Z"
    },
    "timestamp": "2026-12-21T10:15:30Z"
  }
  ```

---

### 2. Get Document Metadata
- **Method & Path:** `GET /api/documents/{id}`
- **Response (`200 OK`):** Returns the document metadata DTO shown above (excluding internal `storageKey` and `sha256Digest`).
- **Errors:** `404 Not Found` if document does not exist or `403 Forbidden` if caller lacks access to the owning institution.

---

### 3. List Documents by Application
- **Method & Path:** `GET /api/documents/application/{applicationId}`
- **Response (`200 OK`):**
  ```json
  {
    "success": true,
    "message": "Success",
    "data": [
      {
        "id": 101,
        "applicationId": 12,
        "documentTypeCode": "FIRE_NOC",
        "originalFilename": "fire_noc_2026.pdf",
        "mimeType": "application/pdf",
        "fileSizeBytes": 248192,
        "status": "EXTRACTED",
        "currentVersion": 1,
        "createdAt": "2026-12-21T10:15:30Z"
      }
    ],
    "timestamp": "2026-12-21T10:15:30Z"
  }
  ```

---

### 4. Trigger / Fetch Extraction Result
- **Method & Path:** `GET /api/documents/{id}/extraction`
- **Response (`200 OK`):**
  ```json
  {
    "success": true,
    "message": "Success",
    "data": {
      "documentId": 101,
      "extractionMethod": "PDFBOX",
      "extractionStatus": "COMPLETED",
      "pageCount": 2,
      "readable": true,
      "confidenceScore": 98.50,
      "structuredFields": {
        "registrationId": "AICTE-2026-0012",
        "issueDate": "2026-01-15",
        "expiryDate": "2027-01-14"
      },
      "extractedAt": "2026-12-21T10:15:35Z"
    },
    "timestamp": "2026-12-21T10:15:35Z"
  }
  ```

## Error Codes Summary

| HTTP Status | Condition |
| --- | --- |
| `400 Bad Request` | Missing `applicationId` / `documentTypeCode`, unknown `documentTypeCode`, or empty file |
| `401 Unauthorized` | Missing or invalid JWT |
| `403 Forbidden` | Uploading or reading another institution's document |
| `404 Not Found` | `applicationId` or `documentId` not found |
| `413 Payload Too Large` | File exceeds configured max upload limit (`10 MB`) |
| `415 Unsupported Media Type` | File extension or signature is not `PDF`, `JPG`, or `PNG` |
