# Document Upload API — Draft Contract

**Endpoint:** `POST /api/documents/upload`  
**Content type:** `multipart/form-data`  
**Authentication:** JWT-protected (coordinate with Member 1)  
**Purpose:** Upload one PDF/JPG/PNG document for an application.

## Request fields
| Field | Type | Required | Notes |
|---|---|---:|---|
| `file` | binary | Yes | PDF, JPG, or PNG only |
| `applicationId` | integer/string | Yes | Match the shared Application ID type |
| `documentTypeCode` | string | Yes | Must refer to an active document type |

## Validation
- Allow only PDF, JPEG, and PNG.
- Validate both extension and actual file signature/content; do not trust browser MIME type alone.
- Initial proposed maximum size: 10 MB (confirm with team configuration).
- Reject empty files, path traversal names, and unsupported formats.
- Generate a UUID storage filename; never use the original filename as a path.
- Verify the authenticated user is permitted to access the application.
- Store outside the public web root.
- Do not log file contents or sensitive extracted text.

## Success response (proposed)
```json
{
  "success": true,
  "message": "Document uploaded successfully",
  "data": {
    "documentId": 101,
    "applicationId": 501,
    "documentTypeCode": "NOC",
    "originalFilename": "sample-valid.pdf",
    "status": "UPLOADED"
  }
}
```

## Error cases (proposed)
- `400` — missing fields, empty file, invalid type, or size limit exceeded.
- `401` — missing/invalid authentication.
- `403` — user cannot access the application.
- `404` — application or document type not found.
- `413` — payload too large (if configured at gateway/server).
- `500` — unexpected server error; return a safe generic message.

## Related endpoints (planned)
- `GET /api/documents/{id}` — document metadata.
- `GET /api/applications/{id}/documents` — list documents for an application.
- `GET /api/documents/{id}/download` — authorized download/preview.

This is a proposal for team agreement, not a claim that these endpoints are already implemented.
