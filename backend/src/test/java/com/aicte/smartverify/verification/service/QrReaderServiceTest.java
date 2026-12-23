package com.aicte.smartverify.verification.service;

import com.aicte.smartverify.verification.dto.QrReadResult;
import com.aicte.smartverify.verification.dto.QrReadResult.QrReadStatus;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;

import static org.assertj.core.api.Assertions.assertThat;

class QrReaderServiceTest {

    private final QrReaderService service = new QrReaderService(new QrImageQualityHelper());

    @Test
    void decodesValidQrBytes() throws Exception {
        BitMatrix matrix = new QRCodeWriter().encode(
                "https://verify.aicte-india.org/cert/EOA-1", BarcodeFormat.QR_CODE, 240, 240);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(MatrixToImageWriter.toBufferedImage(matrix), "PNG", out);

        QrReadResult result = service.readFromBytes(out.toByteArray());

        assertThat(result.isFound()).isTrue();
        assertThat(result.getRawContent()).isEqualTo("https://verify.aicte-india.org/cert/EOA-1");
    }

    @Test
    void flagsBlankAndTinyImagesAsUnreadable() {
        BufferedImage blank = new BufferedImage(160, 160, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < 160; y++) {
            for (int x = 0; x < 160; x++) blank.setRGB(x, y, Color.WHITE.getRGB());
        }
        assertThat(service.readFromImage(blank).getStatus()).isEqualTo(QrReadStatus.BLURRY_OR_UNREADABLE);
        assertThat(service.readFromImage(new BufferedImage(20, 20, BufferedImage.TYPE_INT_RGB)).getStatus())
                .isEqualTo(QrReadStatus.BLURRY_OR_UNREADABLE);
    }

    @Test
    void returnsMissingForCrispImageWithoutQr() {
        BufferedImage checker = new BufferedImage(160, 160, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < 160; y++) {
            for (int x = 0; x < 160; x++) {
                checker.setRGB(x, y, (((x / 8) + (y / 8)) % 2 == 0) ? Color.BLACK.getRGB() : Color.WHITE.getRGB());
            }
        }
        assertThat(service.readFromImage(checker).getStatus()).isEqualTo(QrReadStatus.MISSING_QR);
    }

    @Test
    void handlesEmptyAndInvalidBytes() {
        assertThat(service.readFromBytes(new byte[0]).getStatus()).isEqualTo(QrReadStatus.EMPTY_INPUT);
        assertThat(service.readFromBytes("bad".getBytes()).getStatus()).isEqualTo(QrReadStatus.DECODE_ERROR);
    }
}
