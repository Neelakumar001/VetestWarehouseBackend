package com.stockmanagement.service;

import com.stockmanagement.entity.InStock;
import com.stockmanagement.entity.OutStock;
import com.stockmanagement.entity.EquipmentDetail;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

@Service
public class ExportService {

    public ByteArrayInputStream exportInStocksToExcel(List<InStock> list) throws IOException {
        String[] columns = {"S.No", "Date", "Invoice Number", "Equipment From", "From Location", "Delivery Type", "Supplier Name", "Remarks", "Equipment Name", "Serial Number", "Model", "Qty"};

        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("In-Stock Records");

            // Font & Style for header
            org.apache.poi.ss.usermodel.Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(org.apache.poi.ss.usermodel.IndexedColors.WHITE.getIndex());
            
            CellStyle headerCellStyle = workbook.createCellStyle();
            headerCellStyle.setFont(headerFont);
            headerCellStyle.setFillForegroundColor(org.apache.poi.ss.usermodel.IndexedColors.DARK_BLUE.getIndex());
            headerCellStyle.setFillPattern(org.apache.poi.ss.usermodel.FillPatternType.SOLID_FOREGROUND);

            // Row for Header
            Row headerRow = sheet.createRow(0);
            for (int col = 0; col < columns.length; col++) {
                Cell cell = headerRow.createCell(col);
                cell.setCellValue(columns[col]);
                cell.setCellStyle(headerCellStyle);
            }

            int rowIdx = 1;
            int sNo = 1;
            for (InStock inStock : list) {
                if (inStock.getEquipmentDetails() != null && !inStock.getEquipmentDetails().isEmpty()) {
                    for (EquipmentDetail detail : inStock.getEquipmentDetails()) {
                        Row row = sheet.createRow(rowIdx++);
                        row.createCell(0).setCellValue(sNo++);
                        row.createCell(1).setCellValue(inStock.getDate() != null ? inStock.getDate().toString() : "N/A");
                        row.createCell(2).setCellValue(inStock.getInvoiceNumber() != null ? inStock.getInvoiceNumber() : "N/A");
                        row.createCell(3).setCellValue(inStock.getEquipmentFrom() != null ? inStock.getEquipmentFrom() : "N/A");
                        row.createCell(4).setCellValue(inStock.getFromLocation() != null ? inStock.getFromLocation() : "N/A");
                        row.createCell(5).setCellValue(inStock.getDeliveryType() != null ? inStock.getDeliveryType() : "N/A");
                        row.createCell(6).setCellValue(inStock.getSupplierName() != null ? inStock.getSupplierName() : "N/A");
                        row.createCell(7).setCellValue(inStock.getRemarks() != null ? inStock.getRemarks() : "N/A");
                        row.createCell(8).setCellValue(detail.getEquipmentName() != null ? detail.getEquipmentName() : "N/A");
                        row.createCell(9).setCellValue(formatSerialNumbers(detail));
                        row.createCell(10).setCellValue(detail.getModel() != null ? detail.getModel() : "N/A");
                        row.createCell(11).setCellValue(detail.getQuantity() != null ? detail.getQuantity() : 1);
                    }
                } else {
                    // Fallback for legacy records
                    Row row = sheet.createRow(rowIdx++);
                    row.createCell(0).setCellValue(sNo++);
                    row.createCell(1).setCellValue(inStock.getDate() != null ? inStock.getDate().toString() : "N/A");
                    row.createCell(2).setCellValue(inStock.getInvoiceNumber() != null ? inStock.getInvoiceNumber() : "N/A");
                    row.createCell(3).setCellValue(inStock.getEquipmentFrom() != null ? inStock.getEquipmentFrom() : "N/A");
                    row.createCell(4).setCellValue(inStock.getFromLocation() != null ? inStock.getFromLocation() : "N/A");
                    row.createCell(5).setCellValue(inStock.getDeliveryType() != null ? inStock.getDeliveryType() : "N/A");
                    row.createCell(6).setCellValue(inStock.getSupplierName() != null ? inStock.getSupplierName() : "N/A");
                    row.createCell(7).setCellValue(inStock.getRemarks() != null ? inStock.getRemarks() : "N/A");
                    row.createCell(8).setCellValue("Unknown Equipment");
                    row.createCell(9).setCellValue(inStock.getSerialNumber() != null ? inStock.getSerialNumber() : "N/A");
                    row.createCell(10).setCellValue("N/A");
                    row.createCell(11).setCellValue(inStock.getCount() != null ? inStock.getCount() : 1);
                }
            }

            // Auto-size columns
            for (int col = 0; col < columns.length; col++) {
                sheet.autoSizeColumn(col);
            }

            workbook.write(out);
            return new ByteArrayInputStream(out.toByteArray());
        }
    }

    public ByteArrayInputStream exportOutStocksToExcel(List<OutStock> list) throws IOException {
        String[] columns = {"ID", "Date", "Invoice No", "Equipment Name", "Model", "Serial Number", "Qty", "Purpose", "Dispatched By", "Destination Location", "Destination", "Receiver", "Delivery Type", "Transport Mode", "Vehicle Number", "Remarks", "Created By"};

        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Out-Stock Records");

            org.apache.poi.ss.usermodel.Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(org.apache.poi.ss.usermodel.IndexedColors.WHITE.getIndex());
            
            CellStyle headerCellStyle = workbook.createCellStyle();
            headerCellStyle.setFont(headerFont);
            headerCellStyle.setFillForegroundColor(org.apache.poi.ss.usermodel.IndexedColors.DARK_BLUE.getIndex());
            headerCellStyle.setFillPattern(org.apache.poi.ss.usermodel.FillPatternType.SOLID_FOREGROUND);

            Row headerRow = sheet.createRow(0);
            for (int col = 0; col < columns.length; col++) {
                Cell cell = headerRow.createCell(col);
                cell.setCellValue(columns[col]);
                cell.setCellStyle(headerCellStyle);
            }

            int rowIdx = 1;
            for (OutStock outStock : list) {
                if (outStock.getEquipmentDetails() != null && !outStock.getEquipmentDetails().isEmpty()) {
                    for (EquipmentDetail detail : outStock.getEquipmentDetails()) {
                        Row row = sheet.createRow(rowIdx++);
                        row.createCell(0).setCellValue(outStock.getId());
                        row.createCell(1).setCellValue(outStock.getDate() != null ? outStock.getDate().toString() : "N/A");
                        row.createCell(2).setCellValue(outStock.getInvoiceNumber() != null ? outStock.getInvoiceNumber() : "N/A");
                        row.createCell(3).setCellValue(detail.getEquipmentName() != null ? detail.getEquipmentName() : "N/A");
                        row.createCell(4).setCellValue(detail.getModel() != null ? detail.getModel() : "N/A");
                        row.createCell(5).setCellValue(formatSerialNumbers(detail));
                        row.createCell(6).setCellValue(detail.getQuantity() != null ? detail.getQuantity() : 1);
                        row.createCell(7).setCellValue(outStock.getPurpose() != null ? outStock.getPurpose() : "N/A");
                        row.createCell(8).setCellValue(outStock.getDispatchedBy() != null ? outStock.getDispatchedBy() : "N/A");
                        row.createCell(9).setCellValue(outStock.getDestinationLocation() != null ? outStock.getDestinationLocation() : "N/A");
                        row.createCell(10).setCellValue(outStock.getDestination() != null ? outStock.getDestination() : "N/A");
                        row.createCell(11).setCellValue(outStock.getReceiverName() != null ? outStock.getReceiverName() : "N/A");
                        row.createCell(12).setCellValue(outStock.getDeliveryType() != null ? outStock.getDeliveryType() : "N/A");
                        row.createCell(13).setCellValue(outStock.getTransportMode() != null ? outStock.getTransportMode() : "N/A");
                        row.createCell(14).setCellValue(outStock.getVehicleNumber() != null ? outStock.getVehicleNumber() : "N/A");
                        row.createCell(15).setCellValue(outStock.getRemarks() != null ? outStock.getRemarks() : (outStock.getComments() != null ? outStock.getComments() : "N/A"));
                        row.createCell(16).setCellValue(outStock.getCreatedBy() != null ? outStock.getCreatedBy() : "N/A");
                    }
                } else {
                    Row row = sheet.createRow(rowIdx++);
                    row.createCell(0).setCellValue(outStock.getId());
                    row.createCell(1).setCellValue(outStock.getDate() != null ? outStock.getDate().toString() : "N/A");
                    row.createCell(2).setCellValue(outStock.getInvoiceNumber() != null ? outStock.getInvoiceNumber() : "N/A");
                    row.createCell(3).setCellValue(outStock.getEquipmentName() != null ? outStock.getEquipmentName() : "N/A");
                    row.createCell(4).setCellValue(outStock.getModel() != null ? outStock.getModel() : "N/A");
                    row.createCell(5).setCellValue(outStock.getSerialNumber() != null ? outStock.getSerialNumber() : "N/A");
                    row.createCell(6).setCellValue(outStock.getCount() != null ? outStock.getCount() : 1);
                    row.createCell(7).setCellValue(outStock.getPurpose() != null ? outStock.getPurpose() : "N/A");
                    row.createCell(8).setCellValue(outStock.getDispatchedBy() != null ? outStock.getDispatchedBy() : "N/A");
                    row.createCell(9).setCellValue(outStock.getDestinationLocation() != null ? outStock.getDestinationLocation() : "N/A");
                    row.createCell(10).setCellValue(outStock.getDestination() != null ? outStock.getDestination() : "N/A");
                    row.createCell(11).setCellValue(outStock.getReceiverName() != null ? outStock.getReceiverName() : "N/A");
                    row.createCell(12).setCellValue(outStock.getDeliveryType() != null ? outStock.getDeliveryType() : "N/A");
                    row.createCell(13).setCellValue(outStock.getTransportMode() != null ? outStock.getTransportMode() : "N/A");
                    row.createCell(14).setCellValue(outStock.getVehicleNumber() != null ? outStock.getVehicleNumber() : "N/A");
                    row.createCell(15).setCellValue(outStock.getRemarks() != null ? outStock.getRemarks() : (outStock.getComments() != null ? outStock.getComments() : "N/A"));
                    row.createCell(16).setCellValue(outStock.getCreatedBy() != null ? outStock.getCreatedBy() : "N/A");
                }
            }

            for (int col = 0; col < columns.length; col++) {
                sheet.autoSizeColumn(col);
            }

            workbook.write(out);
            return new ByteArrayInputStream(out.toByteArray());
        }
    }

    private String formatSerialNumbers(EquipmentDetail detail) {
        if (detail.getSerialNumbers() != null && !detail.getSerialNumbers().isEmpty()) {
            java.util.List<String> sns = new java.util.ArrayList<>();
            for (com.stockmanagement.entity.EquipmentSerialNumber esn : detail.getSerialNumbers()) {
                sns.add(esn.getSerialNumber());
            }
            return String.join(", ", sns);
        }
        return detail.getSerialNumber() != null ? detail.getSerialNumber() : "N/A";
    }
}

