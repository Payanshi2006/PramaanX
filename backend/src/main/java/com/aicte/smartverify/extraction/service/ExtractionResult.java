package com.aicte.smartverify.extraction.service;

import com.aicte.smartverify.extraction.entity.ExtractionMethod;

public record ExtractionResult(ExtractionMethod method, String text, int pageCount) {
}
