package com.wineshop.dto.request;

import com.wineshop.entity.enums.PaymentMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;

public class CheckoutRequest {

    @Size(max = 200, message = "A bill can hold at most 200 bottles.")
    private List<String> qrCodes = new ArrayList<>();

    @Valid
    @Size(max = 100, message = "Too many bulk line items.")
    private List<BulkCartItem> bulkItems = new ArrayList<>();

    @NotNull(message = "Payment method is required.")
    private PaymentMethod paymentMethod;

    @Size(max = 20, message = "Customer phone is too long.")
    private String customerPhone;

    private java.math.BigDecimal cashAmount;
    private java.math.BigDecimal upiAmount;
    private java.math.BigDecimal cardAmount;

    public List<String> getQrCodes() {
        return qrCodes;
    }

    public void setQrCodes(List<String> qrCodes) {
        this.qrCodes = qrCodes != null ? qrCodes : new ArrayList<>();
    }

    public List<BulkCartItem> getBulkItems() {
        return bulkItems;
    }

    public void setBulkItems(List<BulkCartItem> bulkItems) {
        this.bulkItems = bulkItems != null ? bulkItems : new ArrayList<>();
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(PaymentMethod paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public String getCustomerPhone() {
        return customerPhone;
    }

    public void setCustomerPhone(String customerPhone) {
        this.customerPhone = customerPhone;
    }

    public java.math.BigDecimal getCashAmount() {
        return cashAmount;
    }

    public void setCashAmount(java.math.BigDecimal cashAmount) {
        this.cashAmount = cashAmount;
    }

    public java.math.BigDecimal getUpiAmount() {
        return upiAmount;
    }

    public void setUpiAmount(java.math.BigDecimal upiAmount) {
        this.upiAmount = upiAmount;
    }

    public java.math.BigDecimal getCardAmount() {
        return cardAmount;
    }

    public void setCardAmount(java.math.BigDecimal cardAmount) {
        this.cardAmount = cardAmount;
    }

    public static class BulkCartItem {
        @NotNull(message = "Product ID is required for bulk item.")
        private Long productId;

        @NotNull(message = "Quantity is required.")
        @Min(value = 1, message = "Quantity must be at least 1.")
        private Integer quantity;

        public Long getProductId() {
            return productId;
        }

        public void setProductId(Long productId) {
            this.productId = productId;
        }

        public Integer getQuantity() {
            return quantity;
        }

        public void setQuantity(Integer quantity) {
            this.quantity = quantity;
        }
    }
}
