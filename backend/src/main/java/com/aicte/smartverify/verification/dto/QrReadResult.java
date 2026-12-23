package com.aicte.smartverify.verification.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Result of scanning an image for a QR code with ZXing. */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QrReadResult {

    public enum QrReadStatus {
        FOUND, MISSING_QR, BLURRY_OR_UNREADABLE, EMPTY_INPUT, DECODE_ERROR
    }

    private QrReadStatus status;
    private String rawContent;
    private String format;
    private double sharpnessScore;
    private String message;

    public boolean isFound() {
        return status == QrReadStatus.FOUND && rawContent != null && !rawContent.isBlank();
    }

    public static QrReadResult found(String content, String format, double sharpness) {
        return QrReadResult.builder()
                .status(QrReadStatus.FOUND).rawContent(content).format(format)
                .sharpnessScore(sharpness).message("QR code decoded").build();
    }

    public static QrReadResult of(QrReadStatus status, double sharpness, String message) {
        return QrReadResult.builder().status(status).sharpnessScore(sharpness).message(message).build();
    }
}
