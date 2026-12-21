# Member 2 — Day 1: 10 Commit Checklist

Make each commit after creating/reviewing the corresponding file. These are ten separate, meaningful changes; do not create empty commits.

1. `docs: add synthetic sample data guidance` — `sample-data/README.md`
2. `docs: add document module overview` — `document/README.md`
3. `docs: add extraction module overview` — `extraction/README.md`
4. `db: draft documents table schema` — add the `documents` table section to `document/schema.sql`
5. `db: draft document types schema` — add the `document_types` table section
6. `db: draft extracted data schema` — `extraction/schema.sql`
7. `docs: add PDFBox dependency and extraction notes` — `docs/pdfbox-setup.md`
8. `docs: add Tesseract Windows setup guide` — `docs/tesseract-setup.md`
9. `docs: define document upload API contract` — `docs/upload-api-spec.md`
10. `feat: add initial document status enum` — `DocumentStatus.java`

The supplied SQL file groups related tables together for convenience. To make commits 4 and 5 separately, add the `documents` and `document_types` table sections in the order listed, committing between them. Keep `document_versions` in the follow-up commit or include it after team review.
