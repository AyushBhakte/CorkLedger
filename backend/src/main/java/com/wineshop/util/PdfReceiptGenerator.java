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
import com.wineshop.entity.enums.PaymentMethod;
import com.wineshop.entity.enums.SaleItemStatus;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;

public final class PdfReceiptGenerator {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd-MM-yyyy hh:mm a");
    private static final Color BRAND_TEAL = new Color(15, 118, 110);    // #0f766e
    private static final Color LIGHT_BG = new Color(245, 247, 240);     // #f5f7f0
    private static final Color ROW_BORDER = new Color(221, 226, 211);   // #dde2d3
    private static final Color TEXT_DARK = new Color(29, 38, 24);       // #1d2618
    private static final Color TEXT_MUTED = new Color(77, 89, 69);      // #4d5945

    private PdfReceiptGenerator() {
    }

    public static byte[] generateReceipt(Sale sale, ShopSettings settings) {
        return generateReceipt(sale, settings, "a5");
    }

    public static byte[] generateReceipt(Sale sale, ShopSettings settings, String format) {
        String mode = format == null ? "a5" : format.trim().toLowerCase();
        boolean thermal58 = "58mm".equals(mode);
        boolean thermal80 = "80mm".equals(mode);
        if (thermal58 || thermal80) {
            return generateThermalReceipt(sale, settings, thermal58);
        }
        return generateA5Receipt(sale, settings);
    }

    private static byte[] generateThermalReceipt(Sale sale, ShopSettings settings, boolean is58) {
        float width = is58 ? 164f : 226f;
        float height = Math.max(320f, 240f + (sale.getItems().size() * 28f));
        float margin = is58 ? 8f : 12f;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(new Rectangle(width, height), margin, margin, margin, margin);
        try {
            PdfWriter.getInstance(doc, out);
            doc.open();

            Font title = new Font(Font.HELVETICA, is58 ? 9.5f : 11f, Font.BOLD, Color.BLACK);
            Font bold = new Font(Font.HELVETICA, is58 ? 6.5f : 7.5f, Font.BOLD, Color.BLACK);
            Font body = new Font(Font.HELVETICA, is58 ? 6.2f : 7.2f, Font.NORMAL, Color.BLACK);
            String rule = is58 ? "------------------------------------" : "--------------------------------------------------";

            Paragraph h = new Paragraph(settings.getShopName(), title);
            h.setAlignment(Element.ALIGN_CENTER);
            doc.add(h);

            Paragraph addr = new Paragraph(settings.getAddress()
                    + (settings.getPhone() != null && !settings.getPhone().isBlank() ? "\nPh: " + settings.getPhone() : ""), body);
            addr.setAlignment(Element.ALIGN_CENTER);
            doc.add(addr);

            Paragraph sep1 = new Paragraph(rule, body);
            sep1.setAlignment(Element.ALIGN_CENTER);
            doc.add(sep1);

            doc.add(new Paragraph("Bill: " + sale.getInvoiceNumber(), bold));
            doc.add(new Paragraph("Date: " + sale.getCreatedAt().format(DATE_FMT), body));
            doc.add(new Paragraph("Staff: " + sale.getSeller().getFullName(), body));
            doc.add(new Paragraph("Pay: " + formatPaymentLine(sale), bold));
            doc.add(sep1);

            PdfPTable tbl = new PdfPTable(new float[]{3.6f, 0.9f, 1.8f});
            tbl.setWidthPercentage(100);
            tbl.addCell(thermalCell("Item", bold, Element.ALIGN_LEFT));
            tbl.addCell(thermalCell("Qty", bold, Element.ALIGN_RIGHT));
            tbl.addCell(thermalCell("Amt", bold, Element.ALIGN_RIGHT));

            for (SaleItem item : sale.getItems()) {
                int qty = item.getQuantity() == null ? 1 : item.getQuantity();
                String statusTag = item.getItemStatus() != null && item.getItemStatus() != SaleItemStatus.SOLD ? " [RET]" : "";
                tbl.addCell(thermalCell(item.getProduct().getName() + " " + item.getProduct().getVolumeMl() + "ml" + statusTag, body, Element.ALIGN_LEFT));
                tbl.addCell(thermalCell(String.valueOf(qty), body, Element.ALIGN_RIGHT));
                tbl.addCell(thermalCell(formatAmount(item.getLineMrp()), body, Element.ALIGN_RIGHT));
            }
            doc.add(tbl);
            doc.add(sep1);

            Paragraph tot = new Paragraph("TOTAL (MRP): Rs. " + formatAmount(sale.getTotalMrpAmount()), bold);
            tot.setAlignment(Element.ALIGN_RIGHT);
            doc.add(tot);

            if (sale.getRefundedAmount() != null && sale.getRefundedAmount().compareTo(BigDecimal.ZERO) > 0) {
                Paragraph ref = new Paragraph("Refunded: Rs. " + formatAmount(sale.getRefundedAmount()), body);
                ref.setAlignment(Element.ALIGN_RIGHT);
                doc.add(ref);
            }

            Paragraph foot = new Paragraph("\nAll taxes included in MRP\nThank you! Visit again.", body);
            foot.setAlignment(Element.ALIGN_CENTER);
            doc.add(foot);

            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to generate thermal receipt", e);
        }
    }

    private static byte[] generateA5Receipt(Sale sale, ShopSettings settings) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A5, 28, 28, 28, 28);
        try {
            PdfWriter.getInstance(doc, out);
            doc.open();

            Font titleFont = new Font(Font.HELVETICA, 15, Font.BOLD, BRAND_TEAL);
            Font subFont = new Font(Font.HELVETICA, 8.5f, Font.NORMAL, TEXT_MUTED);
            Font labelFont = new Font(Font.HELVETICA, 8.5f, Font.BOLD, TEXT_DARK);
            Font valueFont = new Font(Font.HELVETICA, 8.5f, Font.NORMAL, TEXT_DARK);
            Font tableHeadFont = new Font(Font.HELVETICA, 8f, Font.BOLD, Color.WHITE);
            Font totalFont = new Font(Font.HELVETICA, 11f, Font.BOLD, BRAND_TEAL);

            Paragraph shopName = new Paragraph(settings.getShopName(), titleFont);
            shopName.setAlignment(Element.ALIGN_CENTER);
            doc.add(shopName);

            Paragraph address = new Paragraph(settings.getAddress(), subFont);
            address.setAlignment(Element.ALIGN_CENTER);
            doc.add(address);

            StringBuilder meta = new StringBuilder();
            if (settings.getPhone() != null && !settings.getPhone().isBlank()) meta.append("Ph: ").append(settings.getPhone());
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

            Paragraph taxTitle = new Paragraph("RETAIL INVOICE (MRP — ALL TAXES INCLUSIVE)", labelFont);
            taxTitle.setAlignment(Element.ALIGN_CENTER);
            taxTitle.setSpacingAfter(8);
            doc.add(taxTitle);

            PdfPTable infoTable = new PdfPTable(2);
            infoTable.setWidthPercentage(100);
            infoTable.setSpacingAfter(10);
            infoTable.addCell(noBorderCell("Invoice No: " + sale.getInvoiceNumber(), labelFont, Element.ALIGN_LEFT));
            infoTable.addCell(noBorderCell("Date: " + sale.getCreatedAt().format(DATE_FMT), valueFont, Element.ALIGN_RIGHT));
            infoTable.addCell(noBorderCell("Served By: " + sale.getSeller().getFullName(), valueFont, Element.ALIGN_LEFT));
            infoTable.addCell(noBorderCell("Payment: " + formatPaymentLine(sale), labelFont, Element.ALIGN_RIGHT));
            doc.add(infoTable);

            PdfPTable table = new PdfPTable(new float[]{0.8f, 4.3f, 1.3f, 1.0f, 1.8f});
            table.setWidthPercentage(100);
            table.setSpacingAfter(10);

            String[] headers = {"#", "Item & Code", "Vol", "Qty", "MRP (Rs.)"};
            for (int i = 0; i < headers.length; i++) {
                PdfPCell c = new PdfPCell(new Phrase(headers[i], tableHeadFont));
                c.setBackgroundColor(BRAND_TEAL);
                c.setPadding(6);
                c.setBorder(Rectangle.NO_BORDER);
                c.setHorizontalAlignment(i >= 3 ? Element.ALIGN_RIGHT : Element.ALIGN_LEFT);
                table.addCell(c);
            }

            int idx = 1;
            for (SaleItem item : sale.getItems()) {
                String codeLine = item.getBottle() != null
                        ? "\nQR: " + item.getBottle().getQrCode()
                        : (item.getProduct().getEanBarcode() != null ? "\nBarcode: " + item.getProduct().getEanBarcode() : "");
                String statusNote = (item.getItemStatus() != null && item.getItemStatus() != SaleItemStatus.SOLD)
                        ? " [" + item.getItemStatus().name() + "]"
                        : "";
                String itemDesc = item.getProduct().getBrand().getName()
                        + " " + item.getProduct().getName() + statusNote + codeLine;
                int qty = item.getQuantity() == null ? 1 : item.getQuantity();
                Color rowBg = (idx % 2 == 0) ? LIGHT_BG : Color.WHITE;

                table.addCell(itemCell(String.valueOf(idx), valueFont, rowBg, Element.ALIGN_LEFT));
                table.addCell(itemCell(itemDesc, valueFont, rowBg, Element.ALIGN_LEFT));
                table.addCell(itemCell(item.getProduct().getVolumeMl() + " ml", valueFont, rowBg, Element.ALIGN_LEFT));
                table.addCell(itemCell(String.valueOf(qty), valueFont, rowBg, Element.ALIGN_RIGHT));
                table.addCell(itemCell(formatAmount(item.getLineMrp()), valueFont, rowBg, Element.ALIGN_RIGHT));
                idx++;
            }
            doc.add(table);

            PdfPTable totals = new PdfPTable(new float[]{3.2f, 1.8f});
            totals.setWidthPercentage(65);
            totals.setHorizontalAlignment(Element.ALIGN_RIGHT);
            totals.setSpacingAfter(14);

            totals.addCell(totalRowCell("Total Units:", valueFont, Element.ALIGN_RIGHT));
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
            grandLabel.setBorderColor(BRAND_TEAL);
            grandLabel.setPaddingTop(6);
            grandLabel.setHorizontalAlignment(Element.ALIGN_RIGHT);
            totals.addCell(grandLabel);

            PdfPCell grandVal = new PdfPCell(new Phrase("Rs. " + formatAmount(sale.getTotalMrpAmount()), totalFont));
            grandVal.setBorder(Rectangle.TOP);
            grandVal.setBorderColor(BRAND_TEAL);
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

    private static String formatPaymentLine(Sale sale) {
        if (sale.getPaymentMethod() != PaymentMethod.SPLIT) {
            return sale.getPaymentMethod().name();
        }
        StringBuilder sb = new StringBuilder("SPLIT (");
        boolean first = true;
        if (sale.getCashAmount() != null && sale.getCashAmount().compareTo(BigDecimal.ZERO) > 0) {
            sb.append("Cash ").append(formatAmount(sale.getCashAmount()));
            first = false;
        }
        if (sale.getUpiAmount() != null && sale.getUpiAmount().compareTo(BigDecimal.ZERO) > 0) {
            if (!first) sb.append(", ");
            sb.append("UPI ").append(formatAmount(sale.getUpiAmount()));
            first = false;
        }
        if (sale.getCardAmount() != null && sale.getCardAmount().compareTo(BigDecimal.ZERO) > 0) {
            if (!first) sb.append(", ");
            sb.append("Card ").append(formatAmount(sale.getCardAmount()));
        }
        sb.append(")");
        return sb.toString();
    }

    private static PdfPCell thermalCell(String text, Font font, int align) {
        PdfPCell c = new PdfPCell(new Phrase(text, font));
        c.setBorder(Rectangle.NO_BORDER);
        c.setPadding(1.5f);
        c.setHorizontalAlignment(align);
        return c;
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
        c.setBorderColor(ROW_BORDER);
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
        return String.format("%,.2f", value == null ? BigDecimal.ZERO : value);
    }
}
