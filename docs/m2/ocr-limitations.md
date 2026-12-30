# Tesseract OCR Limitations & Fallback Behavior (Owner: M2)

This document summarizes known operational limits of the PramaanX extraction pipeline (`PDFBox` + `Tess4J` / `Tesseract`) so reviewers and operators understand expected accuracy and fallback behavior.

## Known OCR Limitations

1. **Low-contrast, blurry, or heavily skewed scans:** Tesseract accuracy drops significantly on out-of-focus photos, shadows, stamps covering text, or fax-grade scans. `UnreadableScanFlagger` marks these documents `readable = false` with explicit reasons for human review.
2. **Handwritten text & decorative fonts:** The bundled English `eng.traineddata` model targets printed Latin text. Handwritten signatures, cursive notes, or stylized seals are not reliably recognized.
3. **Language coverage:** Only English (`eng`) is installed by default in `backend/Dockerfile`. Regional Indian scripts require installing the corresponding `tesseract-ocr-<lang>` package and configuring `OCR_LANGUAGE`.
4. **Complex multi-column tables & stamps:** `PDFTextStripper` with `sortByPosition` and Tesseract page segmentation may merge adjacent columns or interleave footer/watermark text.
5. **Blank or uniform images:** `TesseractOcrService#isBlankImage` skips OCR and returns an empty string so blank pages are flagged cleanly without unnecessary native calls.
6. **Memory and CPU bounds:**
   - PDF extraction is capped at `50` pages.
   - Image rendering and `ImagePreprocessor` upscaling are capped at `40,000,000` pixels to protect container memory.
   - Default rendering DPI is `300` (`OCR_DPI`).
7. **Thread safety:** `net.sourceforge.tess4j.Tesseract` is not thread-safe; `TesseractOcrService` allocates a fresh instance per OCR call.

## Missing Native Tesseract / Tessdata Behavior

- If `TESSDATA_PREFIX` is unset on Linux, `TesseractOcrService` checks `/usr/share/tesseract-ocr/5/tessdata` and `/usr/share/tesseract-ocr/4.00/tessdata`.
- If `<language>.traineddata` is missing, `TesseractOcrService` throws `ExtractionException("OCR language data is not installed")` before invoking native code (preventing JVM crashes).
- `DocumentExtractionService` catches extraction errors, persists `extraction_status = FAILED`, sets `documents.status = FAILED`, and keeps the API healthy.

## Human-in-the-Loop Recovery

- Officers/Admins can inspect the inline preview (`GET /api/documents/{id}/preview`), correct extracted fields via the Extraction Review endpoint, and re-run extraction (`POST /api/documents/{id}/extract`) after uploading a clearer scan.
- All manual edits are audited (`EXTRACTED_FIELD_EDITED`) with `originalRawText` preserved.
