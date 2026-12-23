package com.aicte.smartverify.verification.service;

import org.springframework.stereotype.Component;

import java.awt.image.BufferedImage;

/** Flags tiny, blank, low-contrast or blurry images that cannot be decoded reliably. */
@Component
public class QrImageQualityHelper {

    public static final int MIN_DIMENSION_PX = 40;
    public static final double MIN_SHARPNESS_SCORE = 12.0;
    public static final double MIN_CONTRAST_STDDEV = 8.0;

    public boolean isTooSmall(BufferedImage image) {
        return image == null || image.getWidth() < MIN_DIMENSION_PX || image.getHeight() < MIN_DIMENSION_PX;
    }

    /** Mean neighbor pixel difference; low scores indicate blur or flat color. */
    public double estimateSharpness(BufferedImage image) {
        if (image == null || image.getWidth() < 2 || image.getHeight() < 2) {
            return 0.0;
        }
        int step = Math.max(1, Math.min(image.getWidth(), image.getHeight()) / 150);
        double total = 0.0;
        long samples = 0L;
        for (int y = 0; y < image.getHeight() - step; y += step) {
            for (int x = 0; x < image.getWidth() - step; x += step) {
                int c = gray(image.getRGB(x, y));
                total += Math.abs(c - gray(image.getRGB(x + step, y)))
                        + Math.abs(c - gray(image.getRGB(x, y + step)));
                samples += 2L;
            }
        }
        return samples == 0L ? 0.0 : total / samples;
    }

    /** Returns a reason string if the image is unreadable, or null if quality looks okay. */
    public String diagnoseUnreadableReason(BufferedImage image, double sharpness) {
        if (isTooSmall(image)) {
            return "QR image resolution is too low for decoding";
        }
        if (estimateContrast(image) < MIN_CONTRAST_STDDEV) {
            return "Image appears blank or low contrast; QR unreadable";
        }
        if (sharpness < MIN_SHARPNESS_SCORE) {
            return String.format("Image appears blurry (sharpness=%.1f)", sharpness);
        }
        return null;
    }

    private double estimateContrast(BufferedImage image) {
        int step = Math.max(1, Math.min(image.getWidth(), image.getHeight()) / 150);
        double sum = 0.0, sumSq = 0.0;
        long count = 0L;
        for (int y = 0; y < image.getHeight(); y += step) {
            for (int x = 0; x < image.getWidth(); x += step) {
                double g = gray(image.getRGB(x, y));
                sum += g;
                sumSq += g * g;
                count++;
            }
        }
        if (count == 0L) return 0.0;
        double mean = sum / count;
        return Math.sqrt(Math.max(0.0, (sumSq / count) - (mean * mean)));
    }

    private int gray(int rgb) {
        return (int) Math.round(0.299 * ((rgb >> 16) & 0xFF) + 0.587 * ((rgb >> 8) & 0xFF) + 0.114 * (rgb & 0xFF));
    }
}
