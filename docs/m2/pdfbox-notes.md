# Apache PDFBox Dependency & Integration Notes

Planned design for M2 (`extraction` module) and shared PDF rendering support (used by M4 ZXing QR scanning).

## Maven Dependency

Add to `backend/pom.xml` when implementing the extraction pipeline (Day 3):

```xml
<dependency>
    <groupId>org.apache.pdfbox</groupId>
    <artifactId>pdfbox</artifactId>
    <version>3.0.4</version>
</dependency>
```

> **Note:** PDFBox 3.x uses `Loader.loadPDF(...)` instead of the removed PDFBox 2.x `PDDocument.load(...)` methods and is compatible with Java 17–25.

## Planned Usage

1. **Digital Text Extraction:** Use `PDFTextStripper` to extract embedded text page-by-page and record `document.getNumberOfPages()` into `extracted_data.page_count`.
2. **Scanned PDF Detection (OCR Trigger):** If extracted text after whitespace normalization has fewer than ~40 alphanumeric characters per page, classify the page/document as scanned and route it through `PDFRenderer` -> Tesseract OCR (`HYBRID` or `TESSERACT`).
3. **Page Rendering for OCR & QR:** Render pages to `BufferedImage` via `PDFRenderer.renderImageWithDPI(pageIndex, 300, ImageType.RGB)`. Use 300 DPI for OCR accuracy without excessive heap allocation.

## Resource & Security Safeguards

- Always open `PDDocument` inside a `try-with-resources` block (`try (PDDocument doc = Loader.loadPDF(file))`).
- Use `IOUtils.createTempFileOnlyStreamCache()` / bounded memory cache for large multi-page PDFs so heap usage stays predictable.
- Reject encrypted/password-protected PDFs with a clear `FAILED` status and user-facing validation error (`UNREADABLE` / `ENCRYPTED_PDF`).
- Cap maximum page count per PDF (e.g., 50 pages) to prevent CPU/memory exhaustion on malformed uploads.
