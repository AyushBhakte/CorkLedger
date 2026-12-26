package com.wineshop.util;

import com.wineshop.dto.response.SaleResponse;
import com.wineshop.dto.response.SalesAggregateResponse;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

public final class ExcelReportGenerator {

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd-MM-yyyy hh:mm a");

    private ExcelReportGenerator() {
    }

    public static byte[] generateSalesExcel(
            BigDecimal totalRevenue,
            long totalBottles,
            List<SaleResponse> sales,
            List<SalesAggregateResponse> byBrand,
            List<SalesAggregateResponse> byProduct,
            List<SalesAggregateResponse> bySeller) {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            CellStyle headerStyle = wb.createCellStyle();
            Font headerFont = wb.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.DARK_RED.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            // Summary sheet
            Sheet summary = wb.createSheet("Summary");
            Row r0 = summary.createRow(0);
            setHeader(r0, 0, "Metric", headerStyle);
            setHeader(r0, 1, "Value", headerStyle);
            addKv(summary, 1, "Total Invoices", sales.size());
            addKv(summary, 2, "Total Bottles Sold", totalBottles);
            addKv(summary, 3, "Total Revenue (INR MRP)", totalRevenue.doubleValue());
            autoSize(summary, 2);

            // Transactions sheet
            Sheet tx = wb.createSheet("Transactions");
            Row txHead = tx.createRow(0);
            String[] txCols = {"Invoice No", "Date & Time", "Seller", "Bottles", "Payment", "Base (INR)", "Included Tax (INR)", "Total MRP (INR)"};
            for (int i = 0; i < txCols.length; i++) setHeader(txHead, i, txCols[i], headerStyle);
            int rowIdx = 1;
            for (SaleResponse s : sales) {
                Row row = tx.createRow(rowIdx++);
                row.createCell(0).setCellValue(s.getInvoiceNumber());
                row.createCell(1).setCellValue(s.getCreatedAt().format(DT_FMT));
                row.createCell(2).setCellValue(s.getSellerName());
                row.createCell(3).setCellValue(s.getTotalBottles());
                row.createCell(4).setCellValue(s.getPaymentMethod().name());
                row.createCell(5).setCellValue(s.getSubtotalBase().doubleValue());
                row.createCell(6).setCellValue(s.getTaxAmount().doubleValue());
                row.createCell(7).setCellValue(s.getTotalMrpAmount().doubleValue());
            }
            autoSize(tx, txCols.length);

            // Brand-wise sheet
            writeAggregateSheet(wb, "Brand-wise", "Brand", byBrand, false, headerStyle);
            writeAggregateSheet(wb, "Product-wise", "Product", byProduct, false, headerStyle);
            writeAggregateSheet(wb, "Seller-wise", "Seller", bySeller, true, headerStyle);

            wb.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to generate Excel sales report", e);
        }
    }

    private static void writeAggregateSheet(
            Workbook wb,
            String sheetName,
            String labelTitle,
            List<SalesAggregateResponse> rows,
            boolean includeInvoices,
            CellStyle headerStyle) {
        Sheet sheet = wb.createSheet(sheetName);
        Row head = sheet.createRow(0);
        int col = 0;
        setHeader(head, col++, labelTitle, headerStyle);
        if (includeInvoices) setHeader(head, col++, "Invoices", headerStyle);
        setHeader(head, col++, "Bottles Sold", headerStyle);
        setHeader(head, col++, "Revenue (INR MRP)", headerStyle);
        int r = 1;
        for (SalesAggregateResponse item : rows) {
            Row row = sheet.createRow(r++);
            int c = 0;
            String display = item.getSecondaryLabel() != null && !item.getSecondaryLabel().isBlank() && !includeInvoices
                    ? item.getSecondaryLabel() + " - " + item.getLabel()
                    : item.getLabel();
            row.createCell(c++).setCellValue(display);
            if (includeInvoices) row.createCell(c++).setCellValue(item.getTransactionsCount());
            row.createCell(c++).setCellValue(item.getQuantitySold());
            row.createCell(c++).setCellValue(item.getTotalRevenue().doubleValue());
        }
        autoSize(sheet, col);
    }

    private static void setHeader(Row row, int col, String text, CellStyle style) {
        Cell cell = row.createCell(col);
        cell.setCellValue(text);
        cell.setCellStyle(style);
    }

    private static void addKv(Sheet sheet, int rowNum, String k, double v) {
        Row r = sheet.createRow(rowNum);
        r.createCell(0).setCellValue(k);
        r.createCell(1).setCellValue(v);
    }

    private static void autoSize(Sheet sheet, int count) {
        for (int i = 0; i < count; i++) {
            sheet.autoSizeColumn(i);
        }
    }
}
