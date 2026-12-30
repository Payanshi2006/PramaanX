package com.aicte.smartverify.extraction.service;

import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ImagePreprocessorTest {

    private final ImagePreprocessor preprocessor = new ImagePreprocessor();

    @Test
    void rejectsNullSourceImage() {
        assertThrows(ExtractionException.class, () -> preprocessor.prepare(null));
    }

    @Test
    void upscalesSmallImageToGrayscale() {
        BufferedImage small = new BufferedImage(400, 200, BufferedImage.TYPE_INT_ARGB);
        BufferedImage result = preprocessor.prepare(small);

        assertEquals(800, result.getWidth());
        assertEquals(400, result.getHeight());
        assertEquals(BufferedImage.TYPE_BYTE_GRAY, result.getType());
    }

    @Test
    void skipsUpscaleWhenWidthAlreadyMeetsMinimum() {
        assertFalse(preprocessor.shouldUpscale(ImagePreprocessor.MIN_WIDTH, 1000));
        assertTrue(preprocessor.shouldUpscale(1000, 1000));
    }

    @Test
    void skipsUpscaleWhenDoublingWouldExceedPixelLimit() {
        assertFalse(preprocessor.shouldUpscale(1400, 10_000));
    }
}
