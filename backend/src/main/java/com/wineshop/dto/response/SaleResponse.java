package com.wineshop.dto.response;

import com.wineshop.entity.Sale;
import com.wineshop.entity.SaleItem;
import com.wineshop.entity.enums.PaymentMethod;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class SaleResponse {

    private Long id;
    private String invoiceNumber;
    private Long sellerId;
    private String sellerName;
    private int totalBottles;
    private BigDecimal subtotalBase;
    private BigDecimal taxRatePercent;
    private BigDecimal taxAmount;
    private BigDecimal totalMrpAmount;
    private PaymentMethod paymentMethod;
    private LocalDateTime createdAt;
    private List<SaleItemResponse> items;

    public static SaleResponse fromEntity(Sale s, boolean includeItems) {
        SaleResponse dto = new SaleResponse();
        dto.id = s.getId();
        dto.invoiceNumber = s.getInvoiceNumber();
        dto.sellerId = s.getSeller().getId();
        dto.sellerName = s.getSeller().getFullName();
        dto.totalBottles = s.getTotalBottles();
        dto.subtotalBase = s.getSubtotalBase();
        dto.taxRatePercent = s.getTaxRatePercent();
        dto.taxAmount = s.getTaxAmount();
        dto.totalMrpAmount = s.getTotalMrpAmount();
        dto.paymentMethod = s.getPaymentMethod();
        dto.createdAt = s.getCreatedAt();
        if (includeItems && s.getItems() != null) {
            dto.items = new ArrayList<>();
            for (SaleItem item : s.getItems()) {
                dto.items.add(SaleItemResponse.fromEntity(item));
            }
        }
        return dto;
    }

    public Long getId() {
        return id;
    }

    public String getInvoiceNumber() {
        return invoiceNumber;
    }

    public Long getSellerId() {
        return sellerId;
    }

    public String getSellerName() {
        return sellerName;
    }

    public int getTotalBottles() {
        return totalBottles;
    }

    public BigDecimal getSubtotalBase() {
        return subtotalBase;
    }

    public BigDecimal getTaxRatePercent() {
        return taxRatePercent;
    }

    public BigDecimal getTaxAmount() {
        return taxAmount;
    }

    public BigDecimal getTotalMrpAmount() {
        return totalMrpAmount;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public List<SaleItemResponse> getItems() {
        return items;
    }

    public static class SaleItemResponse {
        private Long id;
        private Long bottleId;
        private String qrCode;
        private String brandName;
        private String productName;
        private Integer volumeMl;
        private BigDecimal unitMrp;
        private BigDecimal unitBasePrice;
        private BigDecimal unitTaxAmount;

        public static SaleItemResponse fromEntity(SaleItem item) {
            SaleItemResponse dto = new SaleItemResponse();
            dto.id = item.getId();
            dto.bottleId = item.getBottle().getId();
            dto.qrCode = item.getBottle().getQrCode();
            dto.brandName = item.getBottle().getProduct().getBrand().getName();
            dto.productName = item.getBottle().getProduct().getName();
            dto.volumeMl = item.getBottle().getProduct().getVolumeMl();
            dto.unitMrp = item.getUnitMrp();
            dto.unitBasePrice = item.getUnitBasePrice();
            dto.unitTaxAmount = item.getUnitTaxAmount();
            return dto;
        }

        public Long getId() {
            return id;
        }

        public Long getBottleId() {
            return bottleId;
        }

        public String getQrCode() {
            return qrCode;
        }

        public String getBrandName() {
            return brandName;
        }

        public String getProductName() {
            return productName;
        }

        public Integer getVolumeMl() {
            return volumeMl;
        }

        public BigDecimal getUnitMrp() {
            return unitMrp;
        }

        public BigDecimal getUnitBasePrice() {
            return unitBasePrice;
        }

        public BigDecimal getUnitTaxAmount() {
            return unitTaxAmount;
        }
    }
}
