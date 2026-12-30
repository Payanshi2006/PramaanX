package com.aicte.smartverify.extraction.service;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Extracts embedded text from digital PDF files using Apache PDFBox while enforcing
 * a maximum page-count limit to protect server memory.
 */
@Component
public class PdfBoxTextExtractor {

    static final int MAX_PAGES = 50;

    /** Returns the embedded text of each page, in page order. */
    public List<String> extractPages(Path file) {
        try (PDDocument document = Loader.loadPDF(file.toFile())) {
            int pageCount = document.getNumberOfPages();
            if (pageCount > MAX_PAGES) {
                throw new ExtractionException("PDF has more than " + MAX_PAGES + " pages");
            }
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            List<String> pages = new ArrayList<>(pageCount);
            for (int page = 1; page <= pageCount; page++) {
                stripper.setStartPage(page);
                stripper.setEndPage(page);
                pages.add(stripper.getText(document).strip());
            }
            return pages;
        } catch (InvalidPasswordException ex) {
            throw new ExtractionException("PDF is password protected", ex);
        } catch (IOException ex) {
            throw new ExtractionException("PDF could not be read", ex);
        }
    }

    /** Formats extracted pages into a single string with page headers for multi-page PDFs. */
    public String formatPages(List<String> pages) {
        if (pages == null || pages.isEmpty()) {
            return "";
        }
        if (pages.size() == 1) {
            return pages.get(0) == null ? "" : pages.get(0).strip();
        }
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < pages.size(); i++) {
            String text = pages.get(i) == null ? "" : pages.get(i).strip();
            if (text.isEmpty()) {
                continue;
            }
            if (!builder.isEmpty()) {
                builder.append("\n\n");
            }
            builder.append("--- Page ").append(i + 1).append(" ---\n").append(text);
        }
        return builder.toString();
    }
}
