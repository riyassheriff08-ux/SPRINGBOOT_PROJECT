package com.campus.event.service;

import com.campus.event.entity.Event;
import com.campus.event.entity.User;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.borders.Border;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.HorizontalAlignment;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Service
public class CertificateService {

    private static final Logger logger = LoggerFactory.getLogger(CertificateService.class);

    @Value("${app.certificate.directory:./certificates/}")
    private String certificateDirectory;

    /**
     * Generate a PDF certificate for event completion.
     * Returns the PDF as a byte array for download.
     */
    public byte[] generateCertificate(User user, Event event) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            PdfWriter writer = new PdfWriter(baos);
            PdfDocument pdfDocument = new PdfDocument(writer);
            pdfDocument.setDefaultPageSize(PageSize.A4.rotate());
            Document document = new Document(pdfDocument);

            DeviceRgb primaryColor = new DeviceRgb(99, 102, 241);
            DeviceRgb goldColor = new DeviceRgb(245, 158, 11);
            DeviceRgb darkColor = new DeviceRgb(30, 41, 59);

            // Border decoration
            document.add(new Paragraph("\n"));

            // Title
            document.add(new Paragraph("EVENT TICKET & RECEIPT")
                    .setFontSize(32)
                    .setBold()
                    .setFontColor(primaryColor)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginBottom(10));

            document.add(new Paragraph("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
                    .setFontSize(14)
                    .setFontColor(goldColor)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginBottom(20));

            // Body
            document.add(new Paragraph("Issued To")
                    .setFontSize(14)
                    .setFontColor(ColorConstants.GRAY)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginBottom(5));

            document.add(new Paragraph(user.getFullName())
                    .setFontSize(24)
                    .setBold()
                    .setFontColor(darkColor)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginBottom(5));

            document.add(new Paragraph(user.getEmail() + " | " + user.getDepartment())
                    .setFontSize(12)
                    .setFontColor(darkColor)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginBottom(25));

            document.add(new Paragraph("For Event Registration")
                    .setFontSize(14)
                    .setFontColor(ColorConstants.GRAY)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginBottom(5));

            document.add(new Paragraph("\"" + event.getName() + "\"")
                    .setFontSize(22)
                    .setBold()
                    .setFontColor(primaryColor)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginBottom(20));

            // Event details table
            Table table = new Table(UnitValue.createPercentArray(new float[]{1, 1}))
                    .setWidth(UnitValue.createPercentValue(80))
                    .setHorizontalAlignment(HorizontalAlignment.CENTER)
                    .setMarginBottom(20);

            table.addCell(createDetailCell("Event Category:", event.getCategory()));
            table.addCell(createDetailCell("Venue:", event.getVenue()));
            table.addCell(createDetailCell("Date & Time:", event.getEventDate()
                    .format(DateTimeFormatter.ofPattern("dd MMMM yyyy, hh:mm a"))));
            table.addCell(createDetailCell("Organized by:", event.getOrganizer() != null ? event.getOrganizer() : "Campus Admin"));
            
            // Payment info
            String paymentStatusText = event.isPaid() ? "PAID (₹" + event.getPrice() + ")" : "FREE EVENT";
            table.addCell(createDetailCell("Payment Status:", paymentStatusText).setBold());
            table.addCell(createDetailCell("Ticket Number:", "TKT-" + event.getId() + "-" + user.getId()));

            document.add(table);

            document.add(new Paragraph("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
                    .setFontSize(14)
                    .setFontColor(goldColor)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginBottom(15));

            // Footer
            document.add(new Paragraph("Generated on: " + LocalDateTime.now()
                    .format(DateTimeFormatter.ofPattern("dd MMMM yyyy, hh:mm a")))
                    .setFontSize(10)
                    .setFontColor(ColorConstants.GRAY)
                    .setTextAlignment(TextAlignment.CENTER)
                    .setMarginBottom(5));

            document.add(new Paragraph("Smart Campus Event Management System")
                    .setFontSize(12)
                    .setBold()
                    .setFontColor(primaryColor)
                    .setTextAlignment(TextAlignment.CENTER));

            document.close();

            logger.info("Receipt generated for {} - Event: {}", user.getFullName(), event.getName());
            return baos.toByteArray();
        } catch (Exception e) {
            logger.error("Failed to generate certificate: {}", e.getMessage());
            throw new RuntimeException("Failed to generate certificate", e);
        }
    }

    /**
     * Save certificate to file system and return file path.
     */
    public String saveCertificate(User user, Event event) {
        try {
            Path directory = Paths.get(certificateDirectory);
            if (!Files.exists(directory)) {
                Files.createDirectories(directory);
            }

            byte[] pdfBytes = generateCertificate(user, event);
            String fileName = "cert_" + user.getId() + "_event_" + event.getId() + ".pdf";
            Path filePath = directory.resolve(fileName);
            Files.write(filePath, pdfBytes);

            logger.info("Certificate saved to: {}", filePath);
            return filePath.toString();
        } catch (IOException e) {
            logger.error("Failed to save certificate: {}", e.getMessage());
            throw new RuntimeException("Failed to save certificate", e);
        }
    }

    private Cell createDetailCell(String label, String value) {
        return new Cell()
                .add(new Paragraph(label + " " + value)
                        .setFontSize(12)
                        .setTextAlignment(TextAlignment.CENTER))
                .setBorder(Border.NO_BORDER)
                .setPadding(5);
    }
}
