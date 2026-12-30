package com.aicte.smartverify.extraction.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TesseractOcrServiceLinuxPathTest {

    @TempDir
    Path tempDir;

    @Test
    void detectsConfiguredTessdataDirectoryWhenLanguageFileExists() throws IOException {
        Path trainedData = tempDir.resolve("eng.traineddata");
        Files.writeString(trainedData, "synthetic-placeholder");

        TesseractOcrService service = new TesseractOcrService(tempDir.toString(), "eng");

        assertEquals(tempDir.toString(), service.resolveEffectiveTessdataPath());
        assertTrue(service.hasLanguageData(tempDir.toString()));
        assertFalse(service.hasLanguageData(tempDir.resolve("missing").toString()));
    }

    @Test
    void rejectsNonBlankImageWhenConfiguredLanguageDataIsMissing() {
        TesseractOcrService service = new TesseractOcrService(
                tempDir.resolve("no-such-tessdata").toString(), "eng");

        BufferedImage image = new BufferedImage(32, 32, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, 32, 32);
        g.setColor(Color.BLACK);
        g.fillRect(8, 8, 12, 4);
        g.dispose();

        ExtractionException ex = assertThrows(ExtractionException.class, () -> service.recognize(image));
        assertTrue(ex.getMessage().contains("not installed"));
    }

    @Test
    void defaultsBlankLanguageToEnglish() {
        TesseractOcrService service = new TesseractOcrService(" /usr/share/tesseract-ocr/5/tessdata ", " ");
        assertEquals("/usr/share/tesseract-ocr/5/tessdata", service.resolveEffectiveTessdataPath());
    }
}
