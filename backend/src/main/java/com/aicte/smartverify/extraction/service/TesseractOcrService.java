package com.aicte.smartverify.extraction.service;

import lombok.extern.slf4j.Slf4j;
import net.sourceforge.tess4j.Tesseract;
import net.sourceforge.tess4j.TesseractException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;

@Slf4j
@Service
public class TesseractOcrService {

    private final String tessdataPath;
    private final String language;

    public TesseractOcrService(@Value("${app.ocr.tessdata-path:}") String tessdataPath,
                               @Value("${app.ocr.language:eng}") String language) {
        this.tessdataPath = tessdataPath;
        this.language = language;
    }

    public String recognize(BufferedImage image) {
        if (isBlankImage(image)) {
            log.info("Skipping OCR for null or blank image");
            return "";
        }
        // A missing language file can crash the native library, so check first.
        if (!tessdataPath.isBlank()
                && !Files.exists(Path.of(tessdataPath, language + ".traineddata"))) {
            throw new ExtractionException("OCR language data is not installed");
        }
        try {
            // Tesseract instances are not thread safe: use one per call.
            Tesseract tesseract = new Tesseract();
            if (!tessdataPath.isBlank()) {
                tesseract.setDatapath(tessdataPath);
            }
            tesseract.setLanguage(language);
            return tesseract.doOCR(image).strip();
        } catch (TesseractException | UnsatisfiedLinkError | NoClassDefFoundError ex) {
            log.error("Tesseract OCR failed", ex);
            throw new ExtractionException("OCR failed; check the Tesseract installation", ex);
        }
    }

    /** Returns true when an image is null, empty, or contains a single uniform color. */
    boolean isBlankImage(BufferedImage image) {
        if (image == null || image.getWidth() == 0 || image.getHeight() == 0) {
            return true;
        }
        int stepX = Math.max(1, image.getWidth() / 64);
        int stepY = Math.max(1, image.getHeight() / 64);
        int reference = image.getRGB(0, 0);
        for (int y = 0; y < image.getHeight(); y += stepY) {
            for (int x = 0; x < image.getWidth(); x += stepX) {
                if (image.getRGB(x, y) != reference) {
                    return false;
                }
            }
        }
        return true;
    }
}
