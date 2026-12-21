# Tesseract OCR Setup Guide (Windows Development)

Tesseract is intended for scanned PDFs/images where a text layer is unavailable.

## Local setup outline
1. Install a trusted Windows build of Tesseract OCR.
2. During installation, include the language data required by the project (start with English).
3. Note the installed executable path, commonly similar to `C:\Program Files\Tesseract-OCR\tesseract.exe`.
4. Open Command Prompt and run:
   `tesseract --version`
5. If the command is not recognized, add the Tesseract installation folder to the Windows PATH, then reopen the terminal.
6. Verify language data with:
   `tesseract --list-langs`

## Backend integration notes
- Configure the executable path outside source code (environment variable/application config).
- Do not hard-code a developer's machine path in committed Java code.
- Convert PDF pages to images before OCR; use image preprocessing for skew/rotation/contrast in later work.
- Apply page, image-dimension, and processing-time limits.
- Record OCR failures as safe status/error metadata; do not expose stack traces to API clients.

Docker/Linux configuration is scheduled for the later sprint and should be documented separately.
