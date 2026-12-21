# Synthetic Sample Data

Use only generated, fictional documents for development and demonstrations. Never use real student certificates or identity documents.

## Suggested fixtures
1. `sample-valid.pdf` — text-based fictional NOC/certificate with all expected fields.
2. `sample-expired.pdf` — fictional certificate with an expiry date in the past.
3. `sample-mismatch.pdf` — fictional document where the institution name differs from another fixture.
4. `sample-duplicate.pdf` — byte-for-byte copy of another fixture for duplicate-hash testing.
5. `sample-blurry.png` — generated, low-resolution text image for OCR testing.

## Suggested dummy fields
- Student name: Demo Student
- Institution: Example Technical Institute
- Certificate number: DEMO-CERT-0001
- Issue date: 2025-01-15
- Expiry date: 2027-01-15
- Address: 100 Example Road, Jaipur, Rajasthan

All values above are fictional. Generate fixture files locally and confirm that they contain no real personal information before committing.
