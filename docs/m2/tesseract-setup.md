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

## 5. Docker / Linux Container Setup (Day 8)

The backend image (`backend/Dockerfile`) installs `tesseract-ocr` and `tesseract-ocr-eng` on `eclipse-temurin:25-jre`, verifies `eng.traineddata` at build time, and configures the following defaults:

```env
TESSDATA_PREFIX=/usr/share/tesseract-ocr/5/tessdata
OCR_LANGUAGE=eng
OCR_DPI=300
LOCAL_STORAGE_DIR=/data/uploads
```

`TesseractOcrService` checks the configured `app.ocr.tessdata-path` first and falls back to `/usr/share/tesseract-ocr/5/tessdata` or `/usr/share/tesseract-ocr/4.00/tessdata` on Linux when unset, failing gracefully with `ExtractionException` if `<language>.traineddata` is missing.

### Start with Persistent Upload Volume

Use the `compose.m2.yaml` overlay on top of `compose.m3.yaml` to build the OCR-enabled backend and mount the persistent `uploads` volume at `/data/uploads`:

```bash
docker compose --env-file .env.docker -f compose.m3.yaml -f compose.m2.yaml up -d --build
```

### Verify Inside the Container

```bash
JWT_TOKEN="<jwt>" APPLICATION_ID="1" sh backend/scripts/verify-ocr-container.sh
```

See [sample-data/m2/README.md](../../sample-data/m2/README.md) for the synthetic demo document pack and [M2_DAY8_CONTAINER_TEST_EVIDENCE.md](M2_DAY8_CONTAINER_TEST_EVIDENCE.md) for checksums and test notes.
