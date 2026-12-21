# Document Module

Member 2 owns document upload, metadata, storage, and document lifecycle work.

## Day 1 design
- A `Document` belongs to an application (application ownership is managed by the shared application module).
- `DocumentType` describes the category of uploaded file.
- `DocumentVersion` can retain version metadata when a file is replaced.
- Store generated storage names, not user-supplied file paths.
- Keep original filenames only as display metadata; never use them directly as filesystem paths.

## Draft database
See `schema.sql`. Confirm the `applications` table and its primary-key type with Member 1 before running the foreign key.
