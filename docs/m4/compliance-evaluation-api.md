# Compliance Evaluation API (M4, Day 4)

Roles: ADMIN, OFFICER. Responses use the shared `ApiResponse` envelope.

| Method | Path | Purpose |
|---|---|---|
| `POST` | `/api/compliance/{applicationId}/evaluate` | Run the rules and save results |
| `GET` | `/api/compliance/{applicationId}` | Saved checklist and summary score |

```json
{
  "category": "EOA",
  "documents": [
    { "documentId": 11, "documentType": "AFFIDAVIT", "expiryDate": null, "expiryExpected": false },
    { "documentId": 12, "documentType": "NOC", "expiryDate": "2026-01-31", "expiryExpected": true }
  ]
}
```

The document list comes from the caller until the Document module (M2) is merged.
Score is compliant rules divided by applicable rules. Results are advisory.
