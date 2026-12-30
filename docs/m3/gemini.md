# Gemini comparison contract v1

## Inputs and rules

[GeminiPrompt.java](../../backend/src/main/java/com/aicte/smartverify/anomaly/service/GeminiPrompt.java) defines the active instructions and response format. Update the prompt there to keep the runtime and tests aligned.

The backend compares institution_name, registration_id and valid_until. Each field has an expected value from the reference document, an observed value from the document under review and a readable flag. Preserve leading zeros. Keep source PDFs on the backend. When Gemini is disabled or unreachable, continue reviewing local findings and treat the advisory check as incomplete.

Validate against [the schema](analysis.schema.json) and recompute the expected field, reason and severity set locally. Reject repeated fields, omissions and contradictions. Mark invalid output FAILED with INVALID_RESPONSE and create no findings. A timeout is FAILED with TIMEOUT. Neither counts as a clean result.

For a readable registration_id with expected "0012" and observed "12", and all other fields matching, expect

```json
{"version":"1","findings":[{"field":"registration_id","reason":"MISMATCH","severity":"HIGH"}]}
```

Map reason to anomaly_type and field to field_name. Use the [backend environment settings](environment.md).
