package com.ecommerce.service;

import com.ecommerce.entity.Order;
import com.ecommerce.entity.Product;
import com.ecommerce.repository.OrderRepository;
import com.ecommerce.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.*;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ExcelReportService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;

    public byte[] generateSalesReport() throws IOException {
        List<Order> orders = orderRepository.findAll();
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            XSSFSheet sheet = workbook.createSheet("Sales Report");

            // Title
            Row titleRow = sheet.createRow(0);
            Cell titleCell = titleRow.createCell(0);
            titleCell.setCellValue("STYLEVERSE - SALES REPORT");
            CellStyle titleStyle = workbook.createCellStyle();
            XSSFFont titleFont = workbook.createFont();
            titleFont.setBold(true); titleFont.setFontHeightInPoints((short) 16);
            titleStyle.setFont(titleFont);
            titleStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            titleStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            titleCell.setCellStyle(titleStyle);
            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 8));

            // Header
            CellStyle headerStyle = workbook.createCellStyle();
            XSSFFont headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.LIGHT_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setBorderBottom(BorderStyle.THIN);

            Row headerRow = sheet.createRow(2);
            String[] headers = {"Order Number", "Customer", "Email", "Items", "Subtotal",
                                 "Discount", "Delivery", "Total", "Payment", "Status", "Date"};
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
                sheet.setColumnWidth(i, 5000);
            }

            // Data rows
            CellStyle altStyle = workbook.createCellStyle();
            altStyle.setFillForegroundColor(IndexedColors.LIGHT_YELLOW.getIndex());
            altStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            int rowIdx = 3;
            double grandTotal = 0;
            for (Order o : orders) {
                Row row = sheet.createRow(rowIdx++);
                CellStyle rowStyle = (rowIdx % 2 == 0) ? altStyle : workbook.createCellStyle();
                row.createCell(0).setCellValue(o.getOrderNumber());
                row.createCell(1).setCellValue(o.getUser().getName());
                row.createCell(2).setCellValue(o.getUser().getEmail());
                row.createCell(3).setCellValue(o.getItems().size());
                row.createCell(4).setCellValue(o.getSubtotal().doubleValue());
                row.createCell(5).setCellValue(o.getDiscount().doubleValue());
                row.createCell(6).setCellValue(o.getDeliveryCharge().doubleValue());
                row.createCell(7).setCellValue(o.getTotalAmount().doubleValue());
                row.createCell(8).setCellValue(o.getPaymentStatus().name());
                row.createCell(9).setCellValue(o.getStatus().name());
                row.createCell(10).setCellValue(o.getCreatedAt().toString());
                if (o.getPaymentStatus().name().equals("PAID"))
                    grandTotal += o.getTotalAmount().doubleValue();
            }

            // Summary row
            Row totalRow = sheet.createRow(rowIdx + 1);
            CellStyle totalStyle = workbook.createCellStyle();
            XSSFFont totalFont = workbook.createFont();
            totalFont.setBold(true);
            totalStyle.setFont(totalFont);
            totalStyle.setFillForegroundColor(IndexedColors.GREEN.getIndex());
            totalStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            Cell totalLabel = totalRow.createCell(6);
            totalLabel.setCellValue("GRAND TOTAL (PAID):");
            totalLabel.setCellStyle(totalStyle);
            Cell totalVal = totalRow.createCell(7);
            totalVal.setCellValue(grandTotal);
            totalVal.setCellStyle(totalStyle);

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            workbook.write(out);
            return out.toByteArray();
        }
    }

    public byte[] generateInventoryReport() throws IOException {
        List<Product> products = productRepository.findAll();
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            XSSFSheet sheet = workbook.createSheet("Inventory Report");

            Row titleRow = sheet.createRow(0);
            Cell titleCell = titleRow.createCell(0);
            titleCell.setCellValue("STYLEVERSE - INVENTORY REPORT");
            CellStyle titleStyle = workbook.createCellStyle();
            XSSFFont titleFont = workbook.createFont();
            titleFont.setBold(true); titleFont.setFontHeightInPoints((short) 16);
            titleStyle.setFont(titleFont);
            titleCell.setCellStyle(titleStyle);
            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 6));

            Row headerRow = sheet.createRow(2);
            String[] headers = {"ID", "Product Name", "Brand", "Category", "Gender", "Size", "Stock", "Price", "Status"};
            CellStyle headerStyle = workbook.createCellStyle();
            XSSFFont hFont = workbook.createFont(); hFont.setBold(true);
            headerStyle.setFont(hFont);
            headerStyle.setFillForegroundColor(IndexedColors.DARK_TEAL.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            for (int i = 0; i < headers.length; i++) {
                Cell c = headerRow.createCell(i);
                c.setCellValue(headers[i]);
                c.setCellStyle(headerStyle);
                sheet.setColumnWidth(i, 4500);
            }

            int rowIdx = 3;
            for (Product p : products) {
                if (p.getSizes().isEmpty()) {
                    Row row = sheet.createRow(rowIdx++);
                    row.createCell(0).setCellValue(p.getId());
                    row.createCell(1).setCellValue(p.getName());
                    row.createCell(2).setCellValue(p.getBrand());
                    row.createCell(3).setCellValue(p.getCategory().getName());
                    row.createCell(4).setCellValue(p.getGender());
                    row.createCell(5).setCellValue("N/A");
                    row.createCell(6).setCellValue(0);
                    row.createCell(7).setCellValue(p.getPrice().doubleValue());
                    row.createCell(8).setCellValue(p.isActive() ? "Active" : "Inactive");
                } else {
                    for (var size : p.getSizes()) {
                        Row row = sheet.createRow(rowIdx++);
                        row.createCell(0).setCellValue(p.getId());
                        row.createCell(1).setCellValue(p.getName());
                        row.createCell(2).setCellValue(p.getBrand());
                        row.createCell(3).setCellValue(p.getCategory().getName());
                        row.createCell(4).setCellValue(p.getGender());
                        row.createCell(5).setCellValue(size.getSize());

                        Cell stockCell = row.createCell(6);
                        stockCell.setCellValue(size.getStock());
                        if (size.getStock() < 5) {
                            CellStyle lowStyle = workbook.createCellStyle();
                            lowStyle.setFillForegroundColor(IndexedColors.RED.getIndex());
                            lowStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
                            stockCell.setCellStyle(lowStyle);
                        }

                        row.createCell(7).setCellValue(p.getPrice().doubleValue());
                        row.createCell(8).setCellValue(p.isActive() ? "Active" : "Inactive");
                    }
                }
            }

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            workbook.write(out);
            return out.toByteArray();
        }
    }
}
