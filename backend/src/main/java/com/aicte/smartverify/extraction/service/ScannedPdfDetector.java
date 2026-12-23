package com.aicte.smartverify.extraction.service;

import org.springframework.stereotype.Component;

/** A page with very little embedded text is treated as a scan. */
@Component
public class ScannedPdfDetector {

    static final int MIN_CHARS_PER_PAGE = 40;

    public boolean isScanned(String pageText) {
        if (pageText == null) {
            return true;
        }
        return pageText.codePoints().filter(Character::isLetterOrDigit).count() < MIN_CHARS_PER_PAGE;
    }
}
