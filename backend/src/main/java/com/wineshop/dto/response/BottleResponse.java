package com.wineshop.dto.response;

import com.wineshop.entity.Bottle;
import com.wineshop.entity.enums.BottleStatus;
import com.wineshop.entity.enums.QrSource;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public class BottleResponse {

    private Long id;
    private Long productId;
    private Long brandId;
    private String brandName;
    private String productName;
    private String category;
    private Integer volumeMl;
    private BigDecimal mrpPrice;
    private String qrCode;
    private QrSource qrSource;
    private BottleStatus status;
    private String addedByName;
    private LocalDateTime soldAt;
    private LocalDateTime createdAt;

    public static BottleResponse fromEntity(Bottle bt) {
        BottleResponse dto = new BottleResponse();
        dto.id = bt.getId();
        dto.productId = bt.getProduct().getId();
        dto.brandId = bt.getProduct().getBrand().getId();
        dto.brandName = bt.getProduct().getBrand().getName();
        dto.productName = bt.getProduct().getName();
        dto.category = bt.getProduct().getCategory();
        dto.volumeMl = bt.getProduct().getVolumeMl();
        dto.mrpPrice = bt.getProduct().getMrpPrice();
        dto.qrCode = bt.getQrCode();
        dto.qrSource = bt.getQrSource();
        dto.status = bt.getStatus();
        dto.addedByName = bt.getAddedBy() != null ? bt.getAddedBy().getFullName() : null;
        dto.soldAt = bt.getSoldAt();
        dto.createdAt = bt.getCreatedAt();
        return dto;
    }

    public Long getId() {
        return id;
    }

    public Long getProductId() {
        return productId;
    }

    public Long getBrandId() {
        return brandId;
    }

    public String getBrandName() {
        return brandName;
    }

    public String getProductName() {
        return productName;
    }

    public String getCategory() {
        return category;
    }

    public Integer getVolumeMl() {
        return volumeMl;
    }

    public BigDecimal getMrpPrice() {
        return mrpPrice;
    }

    public String getQrCode() {
        return qrCode;
    }

    public QrSource getQrSource() {
        return qrSource;
    }

    public BottleStatus getStatus() {
        return status;
    }

    public String getAddedByName() {
        return addedByName;
    }

    public LocalDateTime getSoldAt() {
        return soldAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
