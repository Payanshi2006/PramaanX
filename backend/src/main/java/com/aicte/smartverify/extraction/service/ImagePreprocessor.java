package com.aicte.smartverify.extraction.service;

import org.springframework.stereotype.Component;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/** Converts to grayscale on a white background and safely enlarges small images. */
@Component
public class ImagePreprocessor {

    static final int MIN_WIDTH = 1500;
    static final long MAX_OUTPUT_PIXELS = 40_000_000L;

    /**
     * Normalizes an input image to grayscale on a white background for Tesseract OCR.
     * Enlarges small images (width below {@link #MIN_WIDTH}) by 2x unless doing so
     * would exceed {@link #MAX_OUTPUT_PIXELS}.
     */
    public BufferedImage prepare(BufferedImage source) {
        if (source == null) {
            throw new ExtractionException("Image could not be read for OCR preprocessing");
        }
        int srcWidth = source.getWidth();
        int srcHeight = source.getHeight();
        if (srcWidth <= 0 || srcHeight <= 0) {
            throw new ExtractionException("Image dimensions must be positive for OCR preprocessing");
        }
        int scale = shouldUpscale(srcWidth, srcHeight) ? 2 : 1;
        int width = srcWidth * scale;
        int height = srcHeight * scale;
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D graphics = result.createGraphics();
        try {
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, width, height);
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            graphics.drawImage(source, 0, 0, width, height, null);
        } finally {
            graphics.dispose();
        }
        return result;
    }

    boolean shouldUpscale(int width, int height) {
        if (width >= MIN_WIDTH) {
            return false;
        }
        long scaledPixels = (long) (width * 2) * (long) (height * 2);
        return scaledPixels <= MAX_OUTPUT_PIXELS;
    }
}
