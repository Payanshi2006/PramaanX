package com.aicte.smartverify.extraction.service;

import org.springframework.stereotype.Component;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/** Converts to grayscale on a white background and enlarges small images. */
@Component
public class ImagePreprocessor {

    static final int MIN_WIDTH = 1500;

    public BufferedImage prepare(BufferedImage source) {
        int scale = source.getWidth() < MIN_WIDTH ? 2 : 1;
        int width = source.getWidth() * scale;
        int height = source.getHeight() * scale;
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
}
