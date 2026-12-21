# Tesseract OCR Setup Guide

Planned setup for M2 (`extraction` module) to extract text from scanned PDFs and `JPG`/`PNG` uploads.

## 1. Java Dependency (Tess4J)

Add to `backend/pom.xml` when implementing OCR services (Day 3):

```xml
<dependency>
    <groupId>net.sourceforge.tess4j</groupId>
    <artifactId>tess4j</artifactId>
    <version>5.13.0</version>
</dependency>
```

## 2. Native Tesseract Installation

Tess4J wraps the native Tesseract engine, so `tesseract` and `eng.traineddata` must be available on the host running the Spring Boot backend.

### Windows
1. Install Tesseract OCR via winget or the UB Mannheim Windows installer:
   ```powershell
   winget install UB-Mannheim.TesseractOCR
   ```
2. Default install path: `C:\Program Files\Tesseract-OCR` (ensure `eng.traineddata` exists in `tessdata\`).
3. Set environment variables or add the install folder to `PATH`:
   - `TESSDATA_PREFIX=C:\Program Files\Tesseract-OCR\tessdata`

### Linux (Ubuntu/Debian)
```bash
sudo apt-get update && sudo apt-get install -y tesseract-ocr tesseract-ocr-eng
```

### macOS (Homebrew)
```bash
brew install tesseract
```

### Verify Installation
```bash
tesseract --version
tesseract --list-langs
```

## 3. Spring Boot Configuration Plan

Configure paths via environment variables (no hardcoded developer machine paths):

```properties
app.ocr.tessdata-path=${TESSDATA_PREFIX:}
app.ocr.language=${OCR_LANGUAGE:eng}
app.ocr.dpi=${OCR_DPI:300}
```

## 4. Operational Notes

- Convert color scans to grayscale and normalize DPI (~300 DPI) before calling `Tesseract.doOCR(...)`.
- If Tesseract binary/tessdata is unavailable or throws `TesseractException`, mark `extracted_data.extraction_status = 'FAILED'`, set `readable = false`, and log a sanitized error without crashing the application startup.
- Keep `Tesseract` instances thread-safe (create per-job or use a pooled/synchronized wrapper; `ITesseract` is not thread-safe across concurrent requests).
