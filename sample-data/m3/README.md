# M3 offline demo

Use a fresh demo database. Set APP_SEED_DEMO_DATA=true and a private DEMO_USER_PASSWORD (at least eight characters) before starting Compose. Leave GEMINI_API_KEY and GEMINI_MODEL empty. The opt-in seeder creates demo users, institutions, applications and document types. It does not upload the PDFs.

1. Sign in as officer@smartverify.local with the configured password. Pick two editable applications belonging to the same institution. Create drafts if needed.
2. In the first application upload affiliation.pdf as AFFILIATION_LETTER and land_mismatch.pdf as LAND_CERTIFICATE. Extract both current versions before comparing.
3. Open Anomalies and compare. Expect one HIGH registration ID mismatch (0012 versus 12). Repeating the comparison on unchanged extractions adds no findings.
4. Upload renamed_copy.pdf as AFFILIATION_LETTER in the second application. Expect one HIGH exact duplicate after commit. The source and copy have identical bytes. Replacing a file in the same application is not this scenario.
5. To demonstrate review, start review, confirm and resolve with comments. Verify each transition in the audit timeline.

The demo uses synthetic records only. These clean PDFs do not request AI. For the ambiguous-name offline path, run DayFiveIntegrationTest and check that the local mismatch survives with one unavailable AI attempt and zero provider requests.
