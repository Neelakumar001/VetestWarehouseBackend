package com.stockmanagement.service;

import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import com.stockmanagement.entity.OutStock;
import com.stockmanagement.entity.InStock;
import com.stockmanagement.entity.EquipmentDetail;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Properties;

@Service
public class PdfService {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @org.springframework.beans.factory.annotation.Value("${app.upload.dir}")
    private String uploadDir;

    private String getLogoPath() {
        try {
            return jdbcTemplate.queryForObject(
                    "SELECT key_value FROM settings WHERE key_name = 'logo_path'",
                    String.class
            );
        } catch (Exception e) {
            return "";
        }
    }

    private Color parseColor(String colorStr, Color defaultColor) {
        try {
            if (colorStr != null && colorStr.startsWith("#")) {
                return Color.decode(colorStr);
            }
        } catch (Exception e) {
            // Fallback
        }
        return defaultColor;
    }

    private Image getLogoImage(String localPath, Properties properties, Color primaryColor, PdfWriter writer) throws Exception {
        if (localPath.endsWith(".svg")) {
            java.io.File file = new java.io.File(localPath);
            if (file.exists()) {
                String content = new String(java.nio.file.Files.readAllBytes(file.toPath()), java.nio.charset.StandardCharsets.UTF_8);
                int base64Index = content.indexOf("base64,");
                if (base64Index != -1) {
                    int start = base64Index + 7;
                    int endQuote = content.indexOf("\"", start);
                    if (endQuote == -1) {
                        endQuote = content.indexOf("'", start);
                    }
                    if (endQuote != -1) {
                        String base64Data = content.substring(start, endQuote).trim();
                        base64Data = base64Data.replaceAll("\\s+", "");
                        byte[] imageBytes = java.util.Base64.getDecoder().decode(base64Data);
                        Image img = Image.getInstance(imageBytes);
                        float w = Float.parseFloat(properties.getProperty("pdf.logo.width", "140"));
                        float h = Float.parseFloat(properties.getProperty("pdf.logo.height", "45"));
                        img.scaleToFit(w, h);
                        img.setAlignment(Element.ALIGN_CENTER);
                        img.setSpacingAfter(15);
                        return img;
                    }
                }
            }
            
            // Fallback vector template if no base64 image content is found in SVG
            PdfContentByte cb = writer.getDirectContent();
            PdfTemplate template = cb.createTemplate(40, 40);
            template.setColorFill(primaryColor);
            template.roundRectangle(2f, 2f, 36f, 36f, 8f);
            template.fill();
            template.setColorStroke(Color.WHITE);
            template.setLineWidth(3f);
            template.setLineCap(PdfContentByte.LINE_CAP_ROUND);
            template.setLineJoin(PdfContentByte.LINE_JOIN_ROUND);
            template.moveTo(11, 20);
            template.lineTo(17, 13);
            template.lineTo(29, 27);
            template.stroke();
            Image vectorImg = Image.getInstance(template);
            vectorImg.scaleToFit(40, 40);
            vectorImg.setAlignment(Element.ALIGN_CENTER);
            vectorImg.setSpacingAfter(15);
            return vectorImg;
        } else {
            Image img = Image.getInstance(localPath);
            float w = Float.parseFloat(properties.getProperty("pdf.logo.width", "140"));
            float h = Float.parseFloat(properties.getProperty("pdf.logo.height", "45"));
            img.scaleToFit(w, h);
            img.setAlignment(Element.ALIGN_CENTER);
            img.setSpacingAfter(15);
            return img;
        }
    }


    public ByteArrayInputStream generateDispatchPdf(OutStock outStock) {
        // 1. Load PDF template properties dynamically
        Properties properties = new Properties();
        try (InputStream is = getClass().getClassLoader().getResourceAsStream("pdf_template.properties")) {
            if (is != null) {
                properties.load(is);
            }
        } catch (Exception e) {
            System.err.println("Could not load pdf_template.properties, using fallback defaults.");
        }

        // Apply default values if properties are missing
        String titleText = properties.getProperty("pdf.title", "SHOCK MANAGEMENT SYSTEM");
        String subtitleText = properties.getProperty("pdf.subtitle", "DISPATCH CHALLAN");
        int titleFontSize = Integer.parseInt(properties.getProperty("pdf.font.title.size", "18"));
        int subtitleFontSize = Integer.parseInt(properties.getProperty("pdf.font.subtitle.size", "14"));
        int headerFontSize = Integer.parseInt(properties.getProperty("pdf.font.header.size", "12"));
        int bodyFontSize = Integer.parseInt(properties.getProperty("pdf.font.body.size", "10"));
        Color primaryColor = parseColor(properties.getProperty("pdf.color.primary", "#23b9d1"), new Color(35, 185, 209));
        Color tableHeaderBgColor = parseColor(properties.getProperty("pdf.color.header.bg", "#f1f5f9"), new Color(241, 245, 249));
        String footerText = properties.getProperty("pdf.footer.text", "Thank you for choosing Stock Manager Enterprise.");

        Document document = new Document(PageSize.A4);
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        try {
            PdfWriter writer = PdfWriter.getInstance(document, out);
            document.open();

            // Font configurations
            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, titleFontSize, Font.BOLD, Color.DARK_GRAY);
            Font subtitleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, subtitleFontSize, Font.BOLD, primaryColor);
            Font sectionHeaderFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, headerFontSize, Font.BOLD, Color.DARK_GRAY);
            Font normalFont = FontFactory.getFont(FontFactory.HELVETICA, bodyFontSize, Font.NORMAL, Color.BLACK);
            Font boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, bodyFontSize, Font.BOLD, Color.BLACK);

            // 2. Company logo support
            String logoPath = getLogoPath();
            if (logoPath != null && !logoPath.isEmpty()) {
                String fileName = logoPath;
                int lastSlash = logoPath.lastIndexOf('/');
                if (lastSlash != -1) {
                    fileName = logoPath.substring(lastSlash + 1);
                }
                String localPath = java.nio.file.Paths.get(uploadDir, fileName).toAbsolutePath().toString();
                try {
                    Image logoImg = getLogoImage(localPath, properties, primaryColor, writer);
                    if (logoImg != null) {
                        document.add(logoImg);
                    }
                } catch (Exception e) {
                    System.err.println("Could not load company logo in PDF: " + e.getMessage());
                }
            }

            // Title
            Paragraph title = new Paragraph(titleText, titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(5);
            document.add(title);

            // Subtitle
            Paragraph subtitle = new Paragraph(subtitleText, subtitleFont);
            subtitle.setAlignment(Element.ALIGN_CENTER);
            subtitle.setSpacingAfter(20);
            document.add(subtitle);

            // Challan Meta Info Table
            PdfPTable infoTable = new PdfPTable(2);
            infoTable.setWidthPercentage(100);
            infoTable.setSpacingAfter(20);

            infoTable.addCell(new Phrase("Invoice Number: " + (outStock.getInvoiceNumber() != null ? outStock.getInvoiceNumber() : "N/A"), boldFont));
            infoTable.addCell(new Phrase("Date: " + outStock.getDate().toString(), normalFont));
            
            infoTable.addCell(new Phrase("Purpose: " + (outStock.getPurpose() != null ? outStock.getPurpose() : "N/A"), normalFont));
            infoTable.addCell(new Phrase("Dispatched By: " + (outStock.getDispatchedBy() != null ? outStock.getDispatchedBy() : "N/A"), normalFont));
            
            infoTable.addCell(new Phrase("From Location: " + (outStock.getFromLocation() != null ? outStock.getFromLocation() : "N/A"), normalFont));
            infoTable.addCell(new Phrase("Destination: " + (outStock.getDestination() != null ? outStock.getDestination() : "N/A"), normalFont));

            infoTable.addCell(new Phrase("Receiver Name: " + (outStock.getReceiverName() != null ? outStock.getReceiverName() : "N/A"), normalFont));
            infoTable.addCell(new Phrase("Delivery Type: " + (outStock.getDeliveryType() != null ? outStock.getDeliveryType() : "N/A"), normalFont));
            
            infoTable.addCell(new Phrase("Remarks: " + (outStock.getRemarks() != null ? outStock.getRemarks() : "N/A"), normalFont));
            infoTable.addCell(new Phrase("Comments: " + (outStock.getComments() != null ? outStock.getComments() : "N/A"), normalFont));

            // Remove border formatting from metadata table
            for (int i = 0; i < infoTable.getRows().size(); i++) {
                PdfPRow row = infoTable.getRow(i);
                if (row != null) {
                    for (PdfPCell cell : row.getCells()) {
                        if (cell != null) {
                            cell.setBorder(Rectangle.NO_BORDER);
                            cell.setPadding(4);
                        }
                    }
                }
            }
            document.add(infoTable);

            // Section Header: Dispatched Items
            Paragraph itemsHeader = new Paragraph("Dispatched Items", sectionHeaderFont);
            itemsHeader.setSpacingAfter(10);
            document.add(itemsHeader);

            // Dispatched Items Table
            String[] headers = properties.getProperty("pdf.table.headers", "S.No,Equipment Name,Model,Serial Number,Qty").split(",");
            PdfPTable table = new PdfPTable(headers.length);
            table.setWidthPercentage(100);
            table.setWidths(new float[]{1f, 3f, 2f, 3f, 1f});
            table.setSpacingAfter(30);

            // Table Header cells dynamically generated
            for (String header : headers) {
                PdfPCell headerCell = new PdfPCell(new Phrase(header.trim(), boldFont));
                headerCell.setBackgroundColor(tableHeaderBgColor);
                headerCell.setPadding(6);
                table.addCell(headerCell);
            }

            // Table Data rows
            int sNo = 1;
            if (outStock.getEquipmentDetails() != null && !outStock.getEquipmentDetails().isEmpty()) {
                for (EquipmentDetail detail : outStock.getEquipmentDetails()) {
                    table.addCell(new Phrase(String.valueOf(sNo++), normalFont));
                    table.addCell(new Phrase(detail.getEquipmentName() != null ? detail.getEquipmentName() : "N/A", normalFont));
                    table.addCell(new Phrase(detail.getModel() != null ? detail.getModel() : "N/A", normalFont));
                    table.addCell(new Phrase(formatSerialNumbersForPdf(detail), normalFont));
                    table.addCell(new Phrase(String.valueOf(detail.getQuantity() != null ? detail.getQuantity() : 1), normalFont));
                }
            } else {
                // Fallback for legacy records
                table.addCell(new Phrase(String.valueOf(sNo++), normalFont));
                table.addCell(new Phrase(outStock.getEquipmentName() != null ? outStock.getEquipmentName() : "N/A", normalFont));
                table.addCell(new Phrase(outStock.getModel() != null ? outStock.getModel() : "N/A", normalFont));
                table.addCell(new Phrase(outStock.getSerialNumber() != null ? outStock.getSerialNumber() : "N/A", normalFont));
                table.addCell(new Phrase(String.valueOf(outStock.getCount() != null ? outStock.getCount() : 1), normalFont));
            }
            document.add(table);

            // Footer / Disclaimer Note
            Paragraph footer = new Paragraph(footerText, FontFactory.getFont(FontFactory.HELVETICA, 8, Font.ITALIC, Color.GRAY));
            footer.setAlignment(Element.ALIGN_CENTER);
            document.add(footer);

            // Close document
            document.close();

        } catch (DocumentException e) {
            e.printStackTrace();
        }

        return new ByteArrayInputStream(out.toByteArray());
    }

    public ByteArrayInputStream generateInStockPdf(InStock inStock) {
        Properties properties = new Properties();
        try (InputStream is = getClass().getClassLoader().getResourceAsStream("pdf_template.properties")) {
            if (is != null) {
                properties.load(is);
            }
        } catch (Exception e) {
            System.err.println("Could not load pdf_template.properties, using fallback defaults.");
        }

        String titleText = properties.getProperty("pdf.title", "SHOCK MANAGEMENT SYSTEM");
        String subtitleText = "IN-STOCK TRANSACTION RECEIPT";
        int titleFontSize = Integer.parseInt(properties.getProperty("pdf.font.title.size", "18"));
        int subtitleFontSize = Integer.parseInt(properties.getProperty("pdf.font.subtitle.size", "14"));
        int headerFontSize = Integer.parseInt(properties.getProperty("pdf.font.header.size", "12"));
        int bodyFontSize = Integer.parseInt(properties.getProperty("pdf.font.body.size", "10"));
        Color primaryColor = parseColor(properties.getProperty("pdf.color.primary", "#23b9d1"), new Color(35, 185, 209));
        Color tableHeaderBgColor = parseColor(properties.getProperty("pdf.color.header.bg", "#f1f5f9"), new Color(241, 245, 249));
        String footerText = properties.getProperty("pdf.footer.text", "Thank you for choosing Stock Manager Enterprise.");

        Document document = new Document(PageSize.A4);
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        try {
            PdfWriter writer = PdfWriter.getInstance(document, out);
            document.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, titleFontSize, Font.BOLD, Color.DARK_GRAY);
            Font subtitleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, subtitleFontSize, Font.BOLD, primaryColor);
            Font sectionHeaderFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, headerFontSize, Font.BOLD, Color.DARK_GRAY);
            Font normalFont = FontFactory.getFont(FontFactory.HELVETICA, bodyFontSize, Font.NORMAL, Color.BLACK);
            Font boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, bodyFontSize, Font.BOLD, Color.BLACK);

            String logoPath = getLogoPath();
            if (logoPath != null && !logoPath.isEmpty()) {
                String fileName = logoPath;
                int lastSlash = logoPath.lastIndexOf('/');
                if (lastSlash != -1) {
                    fileName = logoPath.substring(lastSlash + 1);
                }
                String localPath = java.nio.file.Paths.get(uploadDir, fileName).toAbsolutePath().toString();
                try {
                    Image logoImg = getLogoImage(localPath, properties, primaryColor, writer);
                    if (logoImg != null) {
                        document.add(logoImg);
                    }
                } catch (Exception e) {
                    System.err.println("Could not load company logo in PDF: " + e.getMessage());
                }
            }

            Paragraph title = new Paragraph(titleText, titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(5);
            document.add(title);

            Paragraph subtitle = new Paragraph(subtitleText, subtitleFont);
            subtitle.setAlignment(Element.ALIGN_CENTER);
            subtitle.setSpacingAfter(20);
            document.add(subtitle);

            PdfPTable infoTable = new PdfPTable(2);
            infoTable.setWidthPercentage(100);
            infoTable.setSpacingAfter(20);

            infoTable.addCell(new Phrase("Invoice Number: " + (inStock.getInvoiceNumber() != null ? inStock.getInvoiceNumber() : "N/A"), boldFont));
            infoTable.addCell(new Phrase("Date: " + (inStock.getDate() != null ? inStock.getDate().toString() : "N/A"), normalFont));
            
            infoTable.addCell(new Phrase("Equipment From: " + (inStock.getEquipmentFrom() != null ? inStock.getEquipmentFrom() : "N/A"), normalFont));
            infoTable.addCell(new Phrase("From Location: " + (inStock.getFromLocation() != null ? inStock.getFromLocation() : "N/A"), normalFont));

            infoTable.addCell(new Phrase("Delivery Type: " + (inStock.getDeliveryType() != null ? inStock.getDeliveryType() : "N/A"), normalFont));
            infoTable.addCell(new Phrase("Supplier Name: " + (inStock.getSupplierName() != null ? inStock.getSupplierName() : "N/A"), normalFont));

            infoTable.addCell(new Phrase("Remarks: " + (inStock.getRemarks() != null ? inStock.getRemarks() : "N/A"), normalFont));
            infoTable.addCell(new Phrase("", normalFont));

            for (int i = 0; i < infoTable.getRows().size(); i++) {
                PdfPRow row = infoTable.getRow(i);
                if (row != null) {
                    for (PdfPCell cell : row.getCells()) {
                        if (cell != null) {
                            cell.setBorder(Rectangle.NO_BORDER);
                            cell.setPadding(4);
                        }
                    }
                }
            }
            document.add(infoTable);

            Paragraph itemsHeader = new Paragraph("Received Items", sectionHeaderFont);
            itemsHeader.setSpacingAfter(10);
            document.add(itemsHeader);

            String[] headers = {"S.No", "Equipment Name", "Model", "Serial Number", "Qty"};
            PdfPTable table = new PdfPTable(headers.length);
            table.setWidthPercentage(100);
            table.setWidths(new float[]{1f, 3f, 2f, 3f, 1f});
            table.setSpacingAfter(30);

            for (String header : headers) {
                PdfPCell headerCell = new PdfPCell(new Phrase(header, boldFont));
                headerCell.setBackgroundColor(tableHeaderBgColor);
                headerCell.setPadding(6);
                table.addCell(headerCell);
            }

            int sNo = 1;
            if (inStock.getEquipmentDetails() != null && !inStock.getEquipmentDetails().isEmpty()) {
                for (EquipmentDetail detail : inStock.getEquipmentDetails()) {
                    table.addCell(new Phrase(String.valueOf(sNo++), normalFont));
                    table.addCell(new Phrase(detail.getEquipmentName() != null ? detail.getEquipmentName() : "N/A", normalFont));
                    table.addCell(new Phrase(detail.getModel() != null ? detail.getModel() : "N/A", normalFont));
                    table.addCell(new Phrase(formatSerialNumbersForPdf(detail), normalFont));
                    table.addCell(new Phrase(String.valueOf(detail.getQuantity() != null ? detail.getQuantity() : 1), normalFont));
                }
            } else {
                table.addCell(new Phrase(String.valueOf(sNo++), normalFont));
                table.addCell(new Phrase("Unknown Equipment", normalFont));
                table.addCell(new Phrase("N/A", normalFont));
                table.addCell(new Phrase(inStock.getSerialNumber() != null ? inStock.getSerialNumber() : "N/A", normalFont));
                table.addCell(new Phrase(String.valueOf(inStock.getCount() != null ? inStock.getCount() : 1), normalFont));
            }
            document.add(table);

            Paragraph footer = new Paragraph(footerText, FontFactory.getFont(FontFactory.HELVETICA, 8, Font.ITALIC, Color.GRAY));
            footer.setAlignment(Element.ALIGN_CENTER);
            document.add(footer);

            document.close();

        } catch (DocumentException e) {
            e.printStackTrace();
        }

        return new ByteArrayInputStream(out.toByteArray());
    }

    private String formatSerialNumbersForPdf(EquipmentDetail detail) {
        if (detail.getSerialNumbers() != null && !detail.getSerialNumbers().isEmpty()) {
            java.util.List<String> sns = new java.util.ArrayList<>();
            for (com.stockmanagement.entity.EquipmentSerialNumber esn : detail.getSerialNumbers()) {
                sns.add(esn.getSerialNumber());
            }
            return String.join("\n", sns);
        }
        return detail.getSerialNumber() != null ? detail.getSerialNumber() : "N/A";
    }
}

