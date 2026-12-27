package com.wineshop.util;

import com.wineshop.dto.response.SaleResponse;
import com.wineshop.dto.response.SalesAggregateResponse;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFColor;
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
            XSSFColor brandTeal = new XSSFColor(new byte[]{(byte) 15, (byte) 118, (byte) 110}, null);
            XSSFColor stripeSage = new XSSFColor(new byte[]{(byte) 245, (byte) 247, (byte) 240}, null);
            XSSFColor borderSage = new XSSFColor(new byte[]{(byte) 221, (byte) 226, (byte) 211}, null);

            XSSFCellStyle headerStyle = (XSSFCellStyle) wb.createCellStyle();
            Font headerFont = wb.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(brandTeal);
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            XSSFCellStyle altRowStyle = (XSSFCellStyle) wb.createCellStyle();
            altRowStyle.setFillForegroundColor(stripeSage);
            altRowStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            altRowStyle.setBorderBottom(BorderStyle.THIN);
            altRowStyle.setBottomBorderColor(borderSage);

            CellStyle baseRowStyle = wb.createCellStyle();
            baseRowStyle.setBorderBottom(BorderStyle.THIN);
            ((XSSFCellStyle) baseRowStyle).setBottomBorderColor(borderSage);

            // Summary sheet
            Sheet summary = wb.createSheet("Summary");
            Row r0 = summary.createRow(0);
            setHeader(r0, 0, "Metric", headerStyle);
            setHeader(r0, 1, "Value", headerStyle);
            addKv(summary, 1, "Total Invoices", sales.size(), baseRowStyle);
            addKv(summary, 2, "Total Bottles Sold", totalBottles, altRowStyle);
            addKv(summary, 3, "Total Revenue (INR MRP)", totalRevenue.doubleValue(), baseRowStyle);
            autoSize(summary, 2);

            // Transactions sheet
            Sheet tx = wb.createSheet("Transactions");
            Row txHead = tx.createRow(0);
            String[] txCols = {"Invoice No", "Date & Time", "Seller", "Bottles", "Payment", "Base (INR)", "Included Tax (INR)", "Total MRP (INR)"};
            for (int i = 0; i < txCols.length; i++) setHeader(txHead, i, txCols[i], headerStyle);
            int rowIdx = 1;
            for (SaleResponse s : sales) {
                Row row = tx.createRow(rowIdx);
                CellStyle st = (rowIdx % 2 == 0) ? altRowStyle : baseRowStyle;
                setStyled(row, 0, s.getInvoiceNumber(), st);
                setStyled(row, 1, s.getCreatedAt().format(DT_FMT), st);
                setStyled(row, 2, s.getSellerName(), st);
                setStyledNum(row, 3, s.getTotalBottles(), st);
                setStyled(row, 4, s.getPaymentMethod().name(), st);
                setStyledNum(row, 5, s.getSubtotalBase().doubleValue(), st);
                setStyledNum(row, 6, s.getTaxAmount().doubleValue(), st);
                setStyledNum(row, 7, s.getTotalMrpAmount().doubleValue(), st);
                rowIdx++;
            }
            autoSize(tx, txCols.length);

            // Brand-wise sheet
            writeAggregateSheet(wb, "Brand-wise", "Brand", byBrand, false, headerStyle, baseRowStyle, altRowStyle);
            writeAggregateSheet(wb, "Product-wise", "Product", byProduct, false, headerStyle, baseRowStyle, altRowStyle);
            writeAggregateSheet(wb, "Seller-wise", "Seller", bySeller, true, headerStyle, baseRowStyle, altRowStyle);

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
            CellStyle headerStyle,
            CellStyle baseRowStyle,
            CellStyle altRowStyle) {
        Sheet sheet = wb.createSheet(sheetName);
        Row head = sheet.createRow(0);
        int col = 0;
        setHeader(head, col++, labelTitle, headerStyle);
        if (includeInvoices) setHeader(head, col++, "Invoices", headerStyle);
        setHeader(head, col++, "Bottles Sold", headerStyle);
        setHeader(head, col++, "Revenue (INR MRP)", headerStyle);
        int r = 1;
        for (SalesAggregateResponse item : rows) {
            Row row = sheet.createRow(r);
            CellStyle st = (r % 2 == 0) ? altRowStyle : baseRowStyle;
            int c = 0;
            String display = item.getSecondaryLabel() != null && !item.getSecondaryLabel().isBlank() && !includeInvoices
                    ? item.getSecondaryLabel() + " - " + item.getLabel()
                    : item.getLabel();
            setStyled(row, c++, display, st);
            if (includeInvoices) setStyledNum(row, c++, item.getTransactionsCount(), st);
            setStyledNum(row, c++, item.getQuantitySold(), st);
            setStyledNum(row, c++, item.getTotalRevenue().doubleValue(), st);
            r++;
        }
        autoSize(sheet, col);
    }

    private static void setStyled(Row row, int col, String value, CellStyle style) {
        Cell cell = row.createCell(col);
        cell.setCellValue(value);
        cell.setCellStyle(style);
    }

    private static void setStyledNum(Row row, int col, double value, CellStyle style) {
        Cell cell = row.createCell(col);
        cell.setCellValue(value);
        cell.setCellStyle(style);
    }

    private static void setHeader(Row row, int col, String text, CellStyle style) {
        Cell cell = row.createCell(col);
        cell.setCellValue(text);
        cell.setCellStyle(style);
    }

    private static void addKv(Sheet sheet, int rowNum, String k, double v, CellStyle style) {
        Row r = sheet.createRow(rowNum);
        setStyled(r, 0, k, style);
        setStyledNum(r, 1, v, style);
    }

    private static void autoSize(Sheet sheet, int count) {
        for (int i = 0; i < count; i++) {
            sheet.autoSizeColumn(i);
        }
    }
}
