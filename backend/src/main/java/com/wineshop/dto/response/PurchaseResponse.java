package com.wineshop.dto.response;

import com.wineshop.entity.PurchaseInvoice;
import com.wineshop.entity.PurchaseItem;
import com.wineshop.entity.enums.PurchasePaymentStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class PurchaseResponse {

    private Long id;
    private Long supplierId;
    private String supplierName;
    private String invoiceNumber;
    private LocalDate invoiceDate;
    private BigDecimal totalAmount;
    private PurchasePaymentStatus paymentStatus;
    private String note;
    private String recordedByName;
    private LocalDateTime createdAt;
    private List<PurchaseItemRow> items;

    public static PurchaseResponse fromEntity(PurchaseInvoice pi) {
        PurchaseResponse r = new PurchaseResponse();
        r.id = pi.getId();
        r.supplierId = pi.getSupplier().getId();
        r.supplierName = pi.getSupplier().getName();
        r.invoiceNumber = pi.getInvoiceNumber();
        r.invoiceDate = pi.getInvoiceDate();
        r.totalAmount = pi.getTotalAmount();
        r.paymentStatus = pi.getPaymentStatus();
        r.note = pi.getNote();
        r.recordedByName = pi.getRecordedBy().getFullName();
        r.createdAt = pi.getCreatedAt();
        r.items = pi.getItems().stream().map(PurchaseItemRow::fromEntity).toList();
        return r;
    }

    public Long getId() { return id; }
    public Long getSupplierId() { return supplierId; }
    public String getSupplierName() { return supplierName; }
    public String getInvoiceNumber() { return invoiceNumber; }
    public LocalDate getInvoiceDate() { return invoiceDate; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public PurchasePaymentStatus getPaymentStatus() { return paymentStatus; }
    public String getNote() { return note; }
    public String getRecordedByName() { return recordedByName; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public List<PurchaseItemRow> getItems() { return items; }

    public static class PurchaseItemRow {
        private Long id;
        private Long productId;
        private String brandName;
        private String productName;
        private int volumeMl;
        private int quantity;
        private BigDecimal unitCost;
        private BigDecimal lineTotal;

        public static PurchaseItemRow fromEntity(PurchaseItem i) {
            PurchaseItemRow r = new PurchaseItemRow();
            r.id = i.getId();
            r.productId = i.getProduct().getId();
            r.brandName = i.getProduct().getBrand().getName();
            r.productName = i.getProduct().getName();
            r.volumeMl = i.getProduct().getVolumeMl();
            r.quantity = i.getQuantity();
            r.unitCost = i.getUnitCost();
            r.lineTotal = i.getLineTotal();
            return r;
        }

        public Long getId() { return id; }
        public Long getProductId() { return productId; }
        public String getBrandName() { return brandName; }
        public String getProductName() { return productName; }
        public int getVolumeMl() { return volumeMl; }
        public int getQuantity() { return quantity; }
        public BigDecimal getUnitCost() { return unitCost; }
        public BigDecimal getLineTotal() { return lineTotal; }
    }
}
