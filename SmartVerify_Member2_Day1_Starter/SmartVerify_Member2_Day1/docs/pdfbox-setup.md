# Apache PDFBox Setup Notes

PDFBox is intended for extracting selectable text from text-based PDF files.

## Maven dependency (confirm version with project baseline)
```xml
<dependency>
    <groupId>org.apache.pdfbox</groupId>
    <artifactId>pdfbox</artifactId>
    <version>3.0.5</version>
</dependency>
```

## Initial implementation outline
1. Add the dependency to the backend `pom.xml` (coordinate with the repository owner).
2. Load a PDF from the server-controlled storage path.
3. Use `PDFTextStripper` to extract text.
4. Record page count and extraction method.
5. Treat empty/near-empty text as a possible scanned PDF and route it to OCR.
6. Close PDF resources and handle malformed/encrypted PDFs safely.

## Notes
- Do not accept arbitrary filesystem paths from API requests.
- Apply upload size and page-count limits.
- Keep PDFBox behind a service interface so OCR routing can be added without changing controllers.
- Confirm the dependency version against the team's Java and Spring Boot versions.
