package com.wineshop.dto.response;

import com.wineshop.entity.Sale;
import com.wineshop.entity.SaleItem;
import com.wineshop.entity.enums.PaymentMethod;
import com.wineshop.entity.enums.SaleItemStatus;
import com.wineshop.entity.enums.SaleStatus;
import com.wineshop.entity.enums.TrackingMode;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class SaleResponse {

    private Long id;
    private String invoiceNumber;
    private Long sellerId;
    private String sellerName;
    private String customerPhone;
    private int totalBottles;
    private BigDecimal subtotalBase;
    private BigDecimal taxRatePercent;
    private BigDecimal taxAmount;
    private BigDecimal totalMrpAmount;
    private BigDecimal refundedAmount;
    private BigDecimal netMrpAmount;
    private SaleStatus status;
    private PaymentMethod paymentMethod;
    private BigDecimal cashAmount;
    private BigDecimal upiAmount;
    private BigDecimal cardAmount;
    private LocalDateTime cancelledAt;
    private String cancelReason;
    private LocalDateTime createdAt;
    private List<SaleItemResponse> items;

    public static SaleResponse fromEntity(Sale s, boolean includeItems) {
        SaleResponse dto = new SaleResponse();
        dto.id = s.getId();
        dto.invoiceNumber = s.getInvoiceNumber();
        dto.sellerId = s.getSeller().getId();
        dto.sellerName = s.getSeller().getFullName();
        dto.customerPhone = s.getCustomerPhone();
        dto.totalBottles = s.getTotalBottles();
        dto.subtotalBase = s.getSubtotalBase();
        dto.taxRatePercent = s.getTaxRatePercent();
        dto.taxAmount = s.getTaxAmount();
        dto.totalMrpAmount = s.getTotalMrpAmount();
        BigDecimal refunded = s.getRefundedAmount() == null ? BigDecimal.ZERO : s.getRefundedAmount();
        dto.refundedAmount = refunded;
        dto.netMrpAmount = s.getTotalMrpAmount().subtract(refunded).max(BigDecimal.ZERO);
        dto.status = s.getStatus() == null ? SaleStatus.COMPLETED : s.getStatus();
        dto.paymentMethod = s.getPaymentMethod();
        dto.cashAmount = s.getCashAmount() == null ? BigDecimal.ZERO : s.getCashAmount();
        dto.upiAmount = s.getUpiAmount() == null ? BigDecimal.ZERO : s.getUpiAmount();
        dto.cardAmount = s.getCardAmount() == null ? BigDecimal.ZERO : s.getCardAmount();
        dto.cancelledAt = s.getCancelledAt();
        dto.cancelReason = s.getCancelReason();
        dto.createdAt = s.getCreatedAt();
        if (includeItems && s.getItems() != null) {
            dto.items = new ArrayList<>();
            for (SaleItem item : s.getItems()) {
                dto.items.add(SaleItemResponse.fromEntity(item));
            }
        }
        return dto;
    }

    public Long getId() { return id; }
    public String getInvoiceNumber() { return invoiceNumber; }
    public Long getSellerId() { return sellerId; }
    public String getSellerName() { return sellerName; }
    public String getCustomerPhone() { return customerPhone; }
    public int getTotalBottles() { return totalBottles; }
    public BigDecimal getSubtotalBase() { return subtotalBase; }
    public BigDecimal getTaxRatePercent() { return taxRatePercent; }
    public BigDecimal getTaxAmount() { return taxAmount; }
    public BigDecimal getTotalMrpAmount() { return totalMrpAmount; }
    public BigDecimal getRefundedAmount() { return refundedAmount; }
    public BigDecimal getNetMrpAmount() { return netMrpAmount; }
    public SaleStatus getStatus() { return status; }
    public PaymentMethod getPaymentMethod() { return paymentMethod; }
    public BigDecimal getCashAmount() { return cashAmount; }
    public BigDecimal getUpiAmount() { return upiAmount; }
    public BigDecimal getCardAmount() { return cardAmount; }
    public LocalDateTime getCancelledAt() { return cancelledAt; }
    public String getCancelReason() { return cancelReason; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public List<SaleItemResponse> getItems() { return items; }

    public static class SaleItemResponse {
        private Long id;
        private Long productId;
        private Long bottleId;
        private String qrCode;
        private String eanBarcode;
        private TrackingMode trackingMode;
        private String brandName;
        private String productName;
        private Integer volumeMl;
        private int quantity;
        private BigDecimal unitMrp;
        private BigDecimal lineMrp;
        private BigDecimal unitBasePrice;
        private BigDecimal unitTaxAmount;
        private SaleItemStatus itemStatus;
        private LocalDateTime returnedAt;

        public static SaleItemResponse fromEntity(SaleItem item) {
            SaleItemResponse dto = new SaleItemResponse();
            dto.id = item.getId();
            dto.productId = item.getProduct().getId();
            dto.bottleId = item.getBottle() != null ? item.getBottle().getId() : null;
            dto.qrCode = item.getBottle() != null ? item.getBottle().getQrCode() : null;
            dto.eanBarcode = item.getProduct().getEanBarcode();
            dto.trackingMode = item.getProduct().getTrackingMode();
            dto.brandName = item.getProduct().getBrand().getName();
            dto.productName = item.getProduct().getName();
            dto.volumeMl = item.getProduct().getVolumeMl();
            dto.quantity = item.getQuantity() == null ? 1 : item.getQuantity();
            dto.unitMrp = item.getUnitMrp();
            dto.lineMrp = item.getLineMrp();
            dto.unitBasePrice = item.getUnitBasePrice();
            dto.unitTaxAmount = item.getUnitTaxAmount();
            dto.itemStatus = item.getItemStatus() == null ? SaleItemStatus.SOLD : item.getItemStatus();
            dto.returnedAt = item.getReturnedAt();
            return dto;
        }

        public Long getId() { return id; }
        public Long getProductId() { return productId; }
        public Long getBottleId() { return bottleId; }
        public String getQrCode() { return qrCode; }
        public String getEanBarcode() { return eanBarcode; }
        public TrackingMode getTrackingMode() { return trackingMode; }
        public String getBrandName() { return brandName; }
        public String getProductName() { return productName; }
        public Integer getVolumeMl() { return volumeMl; }
        public int getQuantity() { return quantity; }
        public BigDecimal getUnitMrp() { return unitMrp; }
        public BigDecimal getLineMrp() { return lineMrp; }
        public BigDecimal getUnitBasePrice() { return unitBasePrice; }
        public BigDecimal getUnitTaxAmount() { return unitTaxAmount; }
        public SaleItemStatus getItemStatus() { return itemStatus; }
        public LocalDateTime getReturnedAt() { return returnedAt; }
    }
}
