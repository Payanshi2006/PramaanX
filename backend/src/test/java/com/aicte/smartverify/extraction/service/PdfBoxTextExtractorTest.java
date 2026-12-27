package com.aicte.smartverify.extraction.service;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.encryption.AccessPermission;
import org.apache.pdfbox.pdmodel.encryption.StandardProtectionPolicy;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PdfBoxTextExtractorTest {

    private static final String LINE = "AICTE approval certificate for the academic year 2026-27";

    private final PdfBoxTextExtractor extractor = new PdfBoxTextExtractor();
    private final ScannedPdfDetector detector = new ScannedPdfDetector();

    @TempDir
    Path directory;

    @Test
    void extractsTextPageByPage() throws IOException {
        List<String> pages = extractor.extractPages(createPdf("text.pdf", null, LINE, ""));

        assertEquals(2, pages.size());
        assertEquals(LINE, pages.get(0));
        assertFalse(detector.isScanned(pages.get(0)));
        assertTrue(detector.isScanned(pages.get(1)));
    }

    @Test
    void rejectsPasswordProtectedPdf() throws IOException {
        Path file = createPdf("locked.pdf", "secret", LINE);

        ExtractionException ex = assertThrows(ExtractionException.class, () -> extractor.extractPages(file));
        assertEquals("PDF is password protected", ex.getMessage());
    }

    @Test
    void rejectsCorruptFile() throws IOException {
        Path file = Files.writeString(directory.resolve("broken.pdf"), "not a pdf");

        assertThrows(ExtractionException.class, () -> extractor.extractPages(file));
    }

    @Test
    void rejectsTruncatedAndEmptyPdfFiles() throws IOException {
        Path truncated = Files.writeString(directory.resolve("truncated.pdf"), "%PDF-1.7\n1 0 obj\n<< /Type /Catalog");
        ExtractionException truncatedEx = assertThrows(ExtractionException.class, () -> extractor.extractPages(truncated));
        assertEquals("PDF could not be read", truncatedEx.getMessage());

        Path empty = Files.write(directory.resolve("empty.pdf"), new byte[0]);
        ExtractionException emptyEx = assertThrows(ExtractionException.class, () -> extractor.extractPages(empty));
        assertEquals("PDF could not be read", emptyEx.getMessage());
    }

    @Test
    void formatsEmptyPageListAndSkipsBlankPages() {
        assertEquals("", extractor.formatPages(List.of()));
        assertEquals("--- Page 2 ---\n" + LINE, extractor.formatPages(List.of("", LINE, "   ")));
    }

    private Path createPdf(String name, String password, String... pageTexts) throws IOException {
        Path file = directory.resolve(name);
        try (PDDocument document = new PDDocument()) {
            for (String text : pageTexts) {
                PDPage page = new PDPage();
                document.addPage(page);
                try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                    content.beginText();
                    content.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                    content.newLineAtOffset(50, 700);
                    content.showText(text);
                    content.endText();
                }
            }
            if (password != null) {
                document.protect(new StandardProtectionPolicy(password, password, new AccessPermission()));
            }
            document.save(file.toFile());
        }
        return file;
    }
}
