# Extraction Module

This module converts uploaded document content into machine-readable text and later structured fields.

## Planned flow
1. Load a stored document through the document service.
2. Detect whether the PDF contains selectable text.
3. Use Apache PDFBox for text-based PDFs.
4. Use Tesseract OCR for scanned PDFs/images.
5. Store extracted text and processing metadata.
6. Parse structured fields in the later Day 4 task.

## Day 1 boundary
The SQL below is a draft. Confirm naming and relationships with the team before applying migrations. Avoid storing unnecessary personal data; restrict access to extracted text.
