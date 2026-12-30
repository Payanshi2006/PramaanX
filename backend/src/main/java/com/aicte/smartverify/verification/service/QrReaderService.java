package com.aicte.smartverify.verification.service;

import com.aicte.smartverify.verification.dto.QrReadResult;
import com.aicte.smartverify.verification.dto.QrReadResult.QrReadStatus;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.LuminanceSource;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.NotFoundException;
import com.google.zxing.Result;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.GlobalHistogramBinarizer;
import com.google.zxing.common.HybridBinarizer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Decodes QR codes from PNG/JPEG document images using ZXing. */
@Slf4j
@Service
@RequiredArgsConstructor
public class QrReaderService {

    private final QrImageQualityHelper qualityHelper;

    public QrReadResult readFromBytes(byte[] imageBytes) {
        if (imageBytes == null || imageBytes.length == 0) {
            return QrReadResult.of(QrReadStatus.EMPTY_INPUT, 0.0, "No image bytes supplied");
        }
        try (ByteArrayInputStream in = new ByteArrayInputStream(imageBytes)) {
            BufferedImage image = ImageIO.read(in);
            if (image == null) {
                return QrReadResult.of(QrReadStatus.DECODE_ERROR, 0.0, "Bytes are not a supported image");
            }
            return readFromImage(image);
        } catch (IOException ex) {
            log.warn("QR image read failed: {}", ex.getMessage());
            return QrReadResult.of(QrReadStatus.DECODE_ERROR, 0.0, "Failed to read image bytes");
        }
    }

    public QrReadResult readFromImage(BufferedImage image) {
        if (image == null) {
            return QrReadResult.of(QrReadStatus.EMPTY_INPUT, 0.0, "No image supplied");
        }
        BufferedImage normalized = flattenAlphaToWhite(image);
        double sharpness = qualityHelper.estimateSharpness(normalized);
        if (qualityHelper.isTooSmall(normalized)) {
            return QrReadResult.of(QrReadStatus.BLURRY_OR_UNREADABLE, sharpness,
                    "QR image resolution is too low for decoding");
        }

        MultiFormatReader reader = new MultiFormatReader();
        Map<DecodeHintType, Object> hints = new EnumMap<>(DecodeHintType.class);
        hints.put(DecodeHintType.POSSIBLE_FORMATS, List.of(BarcodeFormat.QR_CODE));
        hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);
        hints.put(DecodeHintType.CHARACTER_SET, "UTF-8");
        reader.setHints(hints);

        LuminanceSource source = new BufferedImageLuminanceSource(normalized);
        Result decoded = decode(reader, new BinaryBitmap(new HybridBinarizer(source)));
        if (decoded == null) {
            decoded = decode(reader, new BinaryBitmap(new GlobalHistogramBinarizer(source)));
        }
        if (decoded != null) {
            if (decoded.getText() == null || decoded.getText().isBlank()) {
                return QrReadResult.of(QrReadStatus.BLURRY_OR_UNREADABLE, sharpness,
                        "QR code decoded with empty content");
            }
            return QrReadResult.found(decoded.getText().trim(), decoded.getBarcodeFormat().name(), sharpness);
        }

        String qualityIssue = qualityHelper.diagnoseUnreadableReason(normalized, sharpness);
        if (qualityIssue != null) {
            return QrReadResult.of(QrReadStatus.BLURRY_OR_UNREADABLE, sharpness, qualityIssue);
        }
        return QrReadResult.of(QrReadStatus.MISSING_QR, sharpness, "No QR code found in image");
    }

    /** Paints images with transparency onto a white RGB background so dark QR modules stay readable. */
    private BufferedImage flattenAlphaToWhite(BufferedImage image) {
        if (!image.getColorModel().hasAlpha()) {
            return image;
        }
        BufferedImage flattened = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = flattened.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, image.getWidth(), image.getHeight());
        g.drawImage(image, 0, 0, null);
        g.dispose();
        return flattened;
    }

    private Result decode(MultiFormatReader reader, BinaryBitmap bitmap) {
        try {
            return reader.decodeWithState(bitmap);
        } catch (NotFoundException ex) {
            return null;
        } finally {
            reader.reset();
        }
    }
}
