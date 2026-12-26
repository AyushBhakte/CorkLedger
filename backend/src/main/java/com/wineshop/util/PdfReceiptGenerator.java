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
import com.wineshop.entity.Sale;
import com.wineshop.entity.SaleItem;
import com.wineshop.entity.ShopSettings;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;

public final class PdfReceiptGenerator {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd-MM-yyyy hh:mm a");
    private static final Color WINE = new Color(107, 29, 47);
    private static final Color LIGHT_BG = new Color(247, 244, 242);

    private PdfReceiptGenerator() {
    }

    public static byte[] generateReceipt(Sale sale, ShopSettings settings) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A5, 28, 28, 28, 28);
        try {
            PdfWriter.getInstance(doc, out);
            doc.open();

            Font titleFont = new Font(Font.HELVETICA, 15, Font.BOLD, WINE);
            Font subFont = new Font(Font.HELVETICA, 8.5f, Font.NORMAL, Color.DARK_GRAY);
            Font labelFont = new Font(Font.HELVETICA, 8.5f, Font.BOLD, Color.BLACK);
            Font valueFont = new Font(Font.HELVETICA, 8.5f, Font.NORMAL, Color.BLACK);
            Font tableHeadFont = new Font(Font.HELVETICA, 8f, Font.BOLD, Color.WHITE);
            Font totalFont = new Font(Font.HELVETICA, 11f, Font.BOLD, WINE);

            // Header
            Paragraph shopName = new Paragraph(settings.getShopName(), titleFont);
            shopName.setAlignment(Element.ALIGN_CENTER);
            doc.add(shopName);

            Paragraph address = new Paragraph(settings.getAddress(), subFont);
            address.setAlignment(Element.ALIGN_CENTER);
            doc.add(address);

            StringBuilder meta = new StringBuilder();
            if (settings.getPhone() != null && !settings.getPhone().isBlank()) {
                meta.append("Ph: ").append(settings.getPhone());
            }
            if (settings.getExciseLicenseNo() != null && !settings.getExciseLicenseNo().isBlank()) {
                if (meta.length() > 0) meta.append("  |  ");
                meta.append("Excise Lic: ").append(settings.getExciseLicenseNo());
            }
            if (settings.getTaxId() != null && !settings.getTaxId().isBlank()) {
                if (meta.length() > 0) meta.append("  |  ");
                meta.append("Tax ID: ").append(settings.getTaxId());
            }
            if (meta.length() > 0) {
                Paragraph metaLine = new Paragraph(meta.toString(), subFont);
                metaLine.setAlignment(Element.ALIGN_CENTER);
                metaLine.setSpacingAfter(8);
                doc.add(metaLine);
            }

            // Invoice title bar
            Paragraph taxTitle = new Paragraph("RETAIL INVOICE (MRP — ALL TAXES INCLUSIVE)", labelFont);
            taxTitle.setAlignment(Element.ALIGN_CENTER);
            taxTitle.setSpacingAfter(8);
            doc.add(taxTitle);

            // Invoice metadata table
            PdfPTable infoTable = new PdfPTable(2);
            infoTable.setWidthPercentage(100);
            infoTable.setSpacingAfter(10);
            infoTable.addCell(noBorderCell("Invoice No: " + sale.getInvoiceNumber(), labelFont, Element.ALIGN_LEFT));
            infoTable.addCell(noBorderCell("Date: " + sale.getCreatedAt().format(DATE_FMT), valueFont, Element.ALIGN_RIGHT));
            infoTable.addCell(noBorderCell("Served By: " + sale.getSeller().getFullName(), valueFont, Element.ALIGN_LEFT));
            infoTable.addCell(noBorderCell("Payment: " + sale.getPaymentMethod().name(), labelFont, Element.ALIGN_RIGHT));
            doc.add(infoTable);

            // Line items table
            PdfPTable table = new PdfPTable(new float[]{1.0f, 4.4f, 1.4f, 1.8f});
            table.setWidthPercentage(100);
            table.setSpacingAfter(10);

            String[] headers = {"#", "Item & QR", "Vol", "MRP (Rs.)"};
            for (int i = 0; i < headers.length; i++) {
                PdfPCell c = new PdfPCell(new Phrase(headers[i], tableHeadFont));
                c.setBackgroundColor(WINE);
                c.setPadding(6);
                c.setBorder(Rectangle.NO_BORDER);
                c.setHorizontalAlignment(i == 3 ? Element.ALIGN_RIGHT : Element.ALIGN_LEFT);
                table.addCell(c);
            }

            int idx = 1;
            for (SaleItem item : sale.getItems()) {
                String itemDesc = item.getBottle().getProduct().getBrand().getName()
                        + " " + item.getBottle().getProduct().getName()
                        + "\nQR: " + item.getBottle().getQrCode();
                Color rowBg = (idx % 2 == 0) ? LIGHT_BG : Color.WHITE;

                table.addCell(itemCell(String.valueOf(idx), valueFont, rowBg, Element.ALIGN_LEFT));
                table.addCell(itemCell(itemDesc, valueFont, rowBg, Element.ALIGN_LEFT));
                table.addCell(itemCell(item.getBottle().getProduct().getVolumeMl() + " ml", valueFont, rowBg, Element.ALIGN_LEFT));
                table.addCell(itemCell(formatAmount(item.getUnitMrp()), valueFont, rowBg, Element.ALIGN_RIGHT));
                idx++;
            }
            doc.add(table);

            // Totals table
            PdfPTable totals = new PdfPTable(new float[]{3.2f, 1.8f});
            totals.setWidthPercentage(65);
            totals.setHorizontalAlignment(Element.ALIGN_RIGHT);
            totals.setSpacingAfter(14);

            totals.addCell(totalRowCell("Total Bottles:", valueFont, Element.ALIGN_RIGHT));
            totals.addCell(totalRowCell(String.valueOf(sale.getTotalBottles()), labelFont, Element.ALIGN_RIGHT));

            if (sale.getTaxRatePercent().compareTo(BigDecimal.ZERO) > 0) {
                totals.addCell(totalRowCell("Taxable Base Value:", valueFont, Element.ALIGN_RIGHT));
                totals.addCell(totalRowCell("Rs. " + formatAmount(sale.getSubtotalBase()), valueFont, Element.ALIGN_RIGHT));

                totals.addCell(totalRowCell("Included Tax (" + sale.getTaxRatePercent() + "%):", valueFont, Element.ALIGN_RIGHT));
                totals.addCell(totalRowCell("Rs. " + formatAmount(sale.getTaxAmount()), valueFont, Element.ALIGN_RIGHT));
            } else {
                totals.addCell(totalRowCell("Taxes (Included in MRP):", valueFont, Element.ALIGN_RIGHT));
                totals.addCell(totalRowCell("Inclusive", valueFont, Element.ALIGN_RIGHT));
            }

            PdfPCell grandLabel = new PdfPCell(new Phrase("NET PAYABLE (MRP):", totalFont));
            grandLabel.setBorder(Rectangle.TOP);
            grandLabel.setPaddingTop(6);
            grandLabel.setHorizontalAlignment(Element.ALIGN_RIGHT);
            totals.addCell(grandLabel);

            PdfPCell grandVal = new PdfPCell(new Phrase("Rs. " + formatAmount(sale.getTotalMrpAmount()), totalFont));
            grandVal.setBorder(Rectangle.TOP);
            grandVal.setPaddingTop(6);
            grandVal.setHorizontalAlignment(Element.ALIGN_RIGHT);
            totals.addCell(grandVal);

            doc.add(totals);

            Paragraph footer = new Paragraph("Thank you for your purchase. Drink responsibly.\nThis is a computer-generated invoice.", subFont);
            footer.setAlignment(Element.ALIGN_CENTER);
            doc.add(footer);

            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to generate PDF receipt", e);
        }
    }

    private static PdfPCell noBorderCell(String text, Font font, int align) {
        PdfPCell c = new PdfPCell(new Phrase(text, font));
        c.setBorder(Rectangle.NO_BORDER);
        c.setPadding(3);
        c.setHorizontalAlignment(align);
        return c;
    }

    private static PdfPCell itemCell(String text, Font font, Color bg, int align) {
        PdfPCell c = new PdfPCell(new Phrase(text, font));
        c.setBackgroundColor(bg);
        c.setBorder(Rectangle.BOTTOM);
        c.setBorderColor(new Color(225, 220, 218));
        c.setPadding(5);
        c.setHorizontalAlignment(align);
        return c;
    }

    private static PdfPCell totalRowCell(String text, Font font, int align) {
        PdfPCell c = new PdfPCell(new Phrase(text, font));
        c.setBorder(Rectangle.NO_BORDER);
        c.setPadding(3);
        c.setHorizontalAlignment(align);
        return c;
    }

    private static String formatAmount(BigDecimal value) {
        return String.format("%,.2f", value);
    }
}
