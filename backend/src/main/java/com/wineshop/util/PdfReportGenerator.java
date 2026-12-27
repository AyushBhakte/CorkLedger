package com.wineshop.util;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.wineshop.dto.response.SaleResponse;
import com.wineshop.dto.response.SalesAggregateResponse;
import com.wineshop.entity.ShopSettings;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

public final class PdfReportGenerator {

    private static final Color BRAND_TEAL = new Color(15, 118, 110);    // #0f766e
    private static final Color LIGHT = new Color(245, 247, 240);        // #f5f7f0
    private static final Color ROW_BORDER = new Color(221, 226, 211);   // #dde2d3
    private static final Color TEXT_DARK = new Color(29, 38, 24);       // #1d2618
    private static final Color TEXT_MUTED = new Color(77, 89, 69);      // #4d5945
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd-MM-yyyy hh:mm a");

    private PdfReportGenerator() {
    }

    public static byte[] generateSalesReport(
            ShopSettings settings,
            LocalDate from,
            LocalDate to,
            BigDecimal totalRevenue,
            long totalBottles,
            List<SaleResponse> sales,
            List<SalesAggregateResponse> byBrand,
            List<SalesAggregateResponse> bySeller) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4.rotate(), 28, 28, 28, 28);
        try {
            PdfWriter.getInstance(doc, out);
            doc.open();

            Font titleFont = new Font(Font.HELVETICA, 16, Font.BOLD, BRAND_TEAL);
            Font sectionFont = new Font(Font.HELVETICA, 11, Font.BOLD, BRAND_TEAL);
            Font subFont = new Font(Font.HELVETICA, 9, Font.NORMAL, TEXT_MUTED);
            Font headFont = new Font(Font.HELVETICA, 8.5f, Font.BOLD, Color.WHITE);
            Font cellFont = new Font(Font.HELVETICA, 8.5f, Font.NORMAL, TEXT_DARK);

            Paragraph title = new Paragraph(settings.getShopName() + " — Sales Report", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            doc.add(title);

            String range = "Period: " + (from != null ? from : "All Time")
                    + " to " + (to != null ? to : "Today")
                    + "   |   Total Bottles Sold: " + totalBottles
                    + "   |   Total Revenue (MRP): Rs. " + String.format("%,.2f", totalRevenue);
            Paragraph sub = new Paragraph(range, subFont);
            sub.setAlignment(Element.ALIGN_CENTER);
            sub.setSpacingAfter(14);
            doc.add(sub);

            // Brand-wise summary
            Paragraph bTitle = new Paragraph("Brand-wise Sales", sectionFont);
            bTitle.setSpacingAfter(4);
            doc.add(bTitle);
            PdfPTable brandTable = new PdfPTable(new float[]{4f, 1.5f, 2f});
            brandTable.setWidthPercentage(65);
            brandTable.setHorizontalAlignment(Element.ALIGN_LEFT);
            brandTable.setSpacingAfter(14);
            addHeaderRow(brandTable, new String[]{"Brand", "Bottles Sold", "Revenue (Rs.)"}, headFont, new int[]{Element.ALIGN_LEFT, Element.ALIGN_RIGHT, Element.ALIGN_RIGHT});
            int r = 0;
            for (SalesAggregateResponse row : byBrand) {
                Color bg = (r++ % 2 == 1) ? LIGHT : Color.WHITE;
                brandTable.addCell(dataCell(row.getLabel(), cellFont, bg, Element.ALIGN_LEFT));
                brandTable.addCell(dataCell(String.valueOf(row.getQuantitySold()), cellFont, bg, Element.ALIGN_RIGHT));
                brandTable.addCell(dataCell(String.format("%,.2f", row.getTotalRevenue()), cellFont, bg, Element.ALIGN_RIGHT));
            }
            doc.add(brandTable);

            // Seller-wise summary
            Paragraph sTitle = new Paragraph("Seller-wise Sales", sectionFont);
            sTitle.setSpacingAfter(4);
            doc.add(sTitle);
            PdfPTable sellerTable = new PdfPTable(new float[]{3.5f, 1.5f, 1.5f, 2f});
            sellerTable.setWidthPercentage(70);
            sellerTable.setHorizontalAlignment(Element.ALIGN_LEFT);
            sellerTable.setSpacingAfter(14);
            addHeaderRow(sellerTable, new String[]{"Seller", "Invoices", "Bottles", "Revenue (Rs.)"}, headFont, new int[]{Element.ALIGN_LEFT, Element.ALIGN_RIGHT, Element.ALIGN_RIGHT, Element.ALIGN_RIGHT});
            r = 0;
            for (SalesAggregateResponse row : bySeller) {
                Color bg = (r++ % 2 == 1) ? LIGHT : Color.WHITE;
                sellerTable.addCell(dataCell(row.getLabel(), cellFont, bg, Element.ALIGN_LEFT));
                sellerTable.addCell(dataCell(String.valueOf(row.getTransactionsCount()), cellFont, bg, Element.ALIGN_RIGHT));
                sellerTable.addCell(dataCell(String.valueOf(row.getQuantitySold()), cellFont, bg, Element.ALIGN_RIGHT));
                sellerTable.addCell(dataCell(String.format("%,.2f", row.getTotalRevenue()), cellFont, bg, Element.ALIGN_RIGHT));
            }
            doc.add(sellerTable);

            // Transactions table
            Paragraph tTitle = new Paragraph("Transactions", sectionFont);
            tTitle.setSpacingAfter(4);
            doc.add(tTitle);
            PdfPTable txTable = new PdfPTable(new float[]{2.4f, 2.2f, 2.2f, 1.1f, 1.3f, 1.8f});
            txTable.setWidthPercentage(100);
            addHeaderRow(txTable,
                    new String[]{"Invoice No", "Date & Time", "Seller", "Bottles", "Payment", "Total MRP (Rs.)"},
                    headFont,
                    new int[]{Element.ALIGN_LEFT, Element.ALIGN_LEFT, Element.ALIGN_LEFT, Element.ALIGN_RIGHT, Element.ALIGN_CENTER, Element.ALIGN_RIGHT});
            r = 0;
            for (SaleResponse s : sales) {
                Color bg = (r++ % 2 == 1) ? LIGHT : Color.WHITE;
                txTable.addCell(dataCell(s.getInvoiceNumber(), cellFont, bg, Element.ALIGN_LEFT));
                txTable.addCell(dataCell(s.getCreatedAt().format(DT_FMT), cellFont, bg, Element.ALIGN_LEFT));
                txTable.addCell(dataCell(s.getSellerName(), cellFont, bg, Element.ALIGN_LEFT));
                txTable.addCell(dataCell(String.valueOf(s.getTotalBottles()), cellFont, bg, Element.ALIGN_RIGHT));
                txTable.addCell(dataCell(s.getPaymentMethod().name(), cellFont, bg, Element.ALIGN_CENTER));
                txTable.addCell(dataCell(String.format("%,.2f", s.getTotalMrpAmount()), cellFont, bg, Element.ALIGN_RIGHT));
            }
            doc.add(txTable);

            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to generate PDF sales report", e);
        }
    }

    private static void addHeaderRow(PdfPTable table, String[] headers, Font font, int[] alignments) {
        for (int i = 0; i < headers.length; i++) {
            PdfPCell c = new PdfPCell(new Phrase(headers[i], font));
            c.setBackgroundColor(BRAND_TEAL);
            c.setBorder(Rectangle.NO_BORDER);
            c.setPadding(6);
            c.setHorizontalAlignment(alignments[i]);
            table.addCell(c);
        }
    }

    private static PdfPCell dataCell(String text, Font font, Color bg, int align) {
        PdfPCell c = new PdfPCell(new Phrase(text, font));
        c.setBackgroundColor(bg);
        c.setBorder(Rectangle.BOTTOM);
        c.setBorderColor(ROW_BORDER);
        c.setPadding(5);
        c.setHorizontalAlignment(align);
        return c;
    }
}
