package com.aicte.smartverify.extraction.dto;

import com.aicte.smartverify.extraction.entity.ExtractedData;
import com.aicte.smartverify.extraction.entity.ExtractionMethod;
import com.aicte.smartverify.extraction.entity.ExtractionStatus;

import java.time.Instant;

public record ExtractedDataResponse(
        Long id, Long documentId, ExtractionMethod extractionMethod,
        ExtractionStatus extractionStatus, Integer pageCount, String rawText,
        boolean readable, String errorMessage, Instant extractedAt) {

    public static ExtractedDataResponse from(ExtractedData data) {
        return new ExtractedDataResponse(data.getId(), data.getDocumentId(),
                data.getExtractionMethod(), data.getExtractionStatus(), data.getPageCount(),
                data.getRawText(), data.isReadable(), data.getErrorMessage(), data.getExtractedAt());
    }
}
