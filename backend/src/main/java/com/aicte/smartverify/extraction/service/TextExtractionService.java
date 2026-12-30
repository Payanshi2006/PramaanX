package com.aicte.smartverify.extraction.service;

import com.aicte.smartverify.extraction.entity.ExtractionMethod;
import lombok.RequiredArgsConstructor;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Routes a stored document to Apache PDFBox, Tesseract OCR, or a hybrid pipeline
 * depending on MIME type and per-page text density. Enforces pixel limits before
 * rendering pages or reading raster images into memory.
 */
@Service
@RequiredArgsConstructor
public class TextExtractionService {

    private static final long MAX_PIXELS = 40_000_000L;

    private final PdfBoxTextExtractor pdfExtractor;
    private final ScannedPdfDetector scanDetector;
    private final TesseractOcrService ocrService;
    private final ImagePreprocessor preprocessor;

    @Value("${app.ocr.dpi:300}")
    private int dpi = 300;

    /**
     * Extracts text and method metadata from the given file according to its validated MIME type.
     *
     * @param file path to the stored document
     * @param mimeType validated MIME type ({@code application/pdf}, {@code image/jpeg}, or {@code image/png})
     * @return extraction method, normalized text, and page count
     */
    public ExtractionResult extract(Path file, String mimeType) {
        return switch (mimeType) {
            case "application/pdf" -> extractPdf(file);
            case "image/jpeg", "image/png" -> extractImage(file);
            default -> throw new ExtractionException("Unsupported file type: " + mimeType);
        };
    }

    private ExtractionResult extractPdf(Path file) {
        List<String> pages = new ArrayList<>(pdfExtractor.extractPages(file));
        List<Integer> scanned = new ArrayList<>();
        for (int i = 0; i < pages.size(); i++) {
            if (scanDetector.isScanned(pages.get(i))) {
                scanned.add(i);
            }
        }
        if (!scanned.isEmpty()) {
            ocrPages(file, pages, scanned);
        }
        ExtractionMethod method = scanned.isEmpty() ? ExtractionMethod.PDFBOX
                : scanned.size() == pages.size() ? ExtractionMethod.TESSERACT
                : ExtractionMethod.HYBRID;
        return new ExtractionResult(method, pdfExtractor.formatPages(pages), pages.size());
    }

    private void ocrPages(Path file, List<String> pages, List<Integer> scanned) {
        try (PDDocument document = Loader.loadPDF(file.toFile())) {
            PDFRenderer renderer = new PDFRenderer(document);
            for (int index : scanned) {
                PDRectangle box = document.getPage(index).getCropBox();
                double scale = dpi / 72.0;
                checkSize(box.getWidth() * scale * box.getHeight() * scale);
                BufferedImage image = renderer.renderImageWithDPI(index, dpi, ImageType.GRAY);
                String text = ocrService.recognize(preprocessor.prepare(image));
                // Keep the embedded text if OCR found less than PDFBox did.
                if (text.length() > pages.get(index).length()) {
                    pages.set(index, text);
                }
            }
        } catch (IOException ex) {
            throw new ExtractionException("PDF pages could not be rendered", ex);
        }
    }

    private ExtractionResult extractImage(Path file) {
        try (ImageInputStream input = ImageIO.createImageInputStream(file.toFile())) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                throw new ExtractionException("Image could not be read");
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(input);
                checkSize((double) reader.getWidth(0) * reader.getHeight(0));
                String text = ocrService.recognize(preprocessor.prepare(reader.read(0)));
                return new ExtractionResult(ExtractionMethod.TESSERACT, text, 1);
            } finally {
                reader.dispose();
            }
        } catch (IOException ex) {
            throw new ExtractionException("Image could not be read", ex);
        }
    }

    private void checkSize(double pixels) {
        if (pixels > MAX_PIXELS) {
            throw new ExtractionException("Page or image is too large to process");
        }
    }
}
