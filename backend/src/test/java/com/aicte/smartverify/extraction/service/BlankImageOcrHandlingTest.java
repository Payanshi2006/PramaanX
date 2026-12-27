package com.aicte.smartverify.extraction.service;

import com.aicte.smartverify.extraction.dto.ParsedFields;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BlankImageOcrHandlingTest {

    private final TesseractOcrService ocrService = new TesseractOcrService("", "eng");
    private final DateParserUtil dateParserUtil = new DateParserUtil();
    private final FieldParserService fieldParserService = new FieldParserService(
            dateParserUtil,
            new CertificateNumberExtractor(),
            new ConfidenceScoreCalculator(dateParserUtil)
    );
    private final UnreadableScanFlagger flagger = new UnreadableScanFlagger();

    @Test
    void returnsEmptyTextForNullAndSolidWhiteImageWithoutCallingNativeOcr() {
        assertEquals("", ocrService.recognize(null));

        BufferedImage blankWhite = new BufferedImage(200, 120, BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D graphics = blankWhite.createGraphics();
        graphics.setColor(Color.WHITE);
        graphics.fillRect(0, 0, 200, 120);
        graphics.dispose();

        assertTrue(ocrService.isBlankImage(blankWhite));
        assertEquals("", ocrService.recognize(blankWhite));
    }

    @Test
    void detectsNonBlankImageAndFlagsBlankOcrResultUnreadable() {
        BufferedImage withInk = new BufferedImage(100, 60, BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D graphics = withInk.createGraphics();
        graphics.setColor(Color.WHITE);
        graphics.fillRect(0, 0, 100, 60);
        graphics.setColor(Color.BLACK);
        graphics.fillRect(20, 20, 30, 10);
        graphics.dispose();

        assertFalse(ocrService.isBlankImage(withInk));

        ParsedFields parsed = fieldParserService.parse("");
        UnreadableScanFlagger.FlagResult readability = flagger.evaluate("", parsed, true);
        assertEquals(0.0, parsed.confidenceScore());
        assertTrue(parsed.lowConfidence());
        assertFalse(readability.readable());
    }
}
