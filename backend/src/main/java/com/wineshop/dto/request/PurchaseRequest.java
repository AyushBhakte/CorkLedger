package com.wineshop.dto.request;

import com.wineshop.entity.enums.PurchasePaymentStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class PurchaseRequest {

    @NotNull(message = "Supplier is required.")
    private Long supplierId;

    @NotBlank(message = "Invoice number is required.")
    @Size(max = 80)
    private String invoiceNumber;

    @NotNull(message = "Invoice date is required.")
    private LocalDate invoiceDate;

    private PurchasePaymentStatus paymentStatus = PurchasePaymentStatus.PAID;

    @Size(max = 300)
    private String note;

    @NotEmpty(message = "Add at least one item.")
    @Valid
    private List<PurchaseItemInput> items;

    public Long getSupplierId() { return supplierId; }
    public void setSupplierId(Long supplierId) { this.supplierId = supplierId; }
    public String getInvoiceNumber() { return invoiceNumber; }
    public void setInvoiceNumber(String invoiceNumber) { this.invoiceNumber = invoiceNumber; }
    public LocalDate getInvoiceDate() { return invoiceDate; }
    public void setInvoiceDate(LocalDate invoiceDate) { this.invoiceDate = invoiceDate; }
    public PurchasePaymentStatus getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(PurchasePaymentStatus paymentStatus) { this.paymentStatus = paymentStatus; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public List<PurchaseItemInput> getItems() { return items; }
    public void setItems(List<PurchaseItemInput> items) { this.items = items; }

    public static class PurchaseItemInput {
        @NotNull(message = "Product is required.")
        private Long productId;

        @NotNull(message = "Quantity is required.")
        @Min(value = 1, message = "Quantity must be at least 1.")
        private Integer quantity;

        @NotNull(message = "Unit cost is required.")
        @DecimalMin(value = "0.00", message = "Unit cost cannot be negative.")
        private BigDecimal unitCost;

        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }
        public Integer getQuantity() { return quantity; }
        public void setQuantity(Integer quantity) { this.quantity = quantity; }
        public BigDecimal getUnitCost() { return unitCost; }
        public void setUnitCost(BigDecimal unitCost) { this.unitCost = unitCost; }
    }
}
