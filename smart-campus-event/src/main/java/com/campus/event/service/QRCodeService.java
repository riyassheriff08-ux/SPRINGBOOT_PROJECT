package com.campus.event.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Base64;

@Service
public class QRCodeService {

    private static final Logger logger = LoggerFactory.getLogger(QRCodeService.class);

    @Value("${app.qrcode.directory:./qrcodes/}")
    private String qrCodeDirectory;

    /**
     * Generate a QR code as a Base64-encoded PNG string.
     * The QR encodes: "REG-{registrationId}|USER-{userId}|EVENT-{eventId}|{eventName}"
     */
    public String generateQRCodeBase64(Long registrationId, Long userId, Long eventId, String eventName) {
        String qrContent = String.format("REG-%d|USER-%d|EVENT-%d|%s", registrationId, userId, eventId, eventName);
        try {
            QRCodeWriter qrCodeWriter = new QRCodeWriter();
            BitMatrix bitMatrix = qrCodeWriter.encode(qrContent, BarcodeFormat.QR_CODE, 300, 300);

            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(bitMatrix, "PNG", outputStream);

            String base64 = Base64.getEncoder().encodeToString(outputStream.toByteArray());
            logger.info("QR Code generated for registration ID: {}", registrationId);
            return "data:image/png;base64," + base64;
        } catch (WriterException | IOException e) {
            logger.error("Failed to generate QR code: {}", e.getMessage());
            throw new RuntimeException("Failed to generate QR code", e);
        }
    }

    /**
     * Save QR code as a PNG file and return the file path.
     */
    public String saveQRCodeToFile(Long registrationId, Long userId, Long eventId, String eventName) {
        String qrContent = String.format("REG-%d|USER-%d|EVENT-%d|%s", registrationId, userId, eventId, eventName);
        try {
            Path directory = Paths.get(qrCodeDirectory);
            if (!Files.exists(directory)) {
                Files.createDirectories(directory);
            }

            QRCodeWriter qrCodeWriter = new QRCodeWriter();
            BitMatrix bitMatrix = qrCodeWriter.encode(qrContent, BarcodeFormat.QR_CODE, 300, 300);

            String fileName = "qr_reg_" + registrationId + ".png";
            Path filePath = directory.resolve(fileName);
            MatrixToImageWriter.writeToPath(bitMatrix, "PNG", filePath);

            logger.info("QR Code saved to: {}", filePath);
            return filePath.toString();
        } catch (WriterException | IOException e) {
            logger.error("Failed to save QR code: {}", e.getMessage());
            throw new RuntimeException("Failed to save QR code", e);
        }
    }
}
