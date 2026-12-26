package com.wineshop.dto.response;

import com.wineshop.entity.Product;
import com.wineshop.entity.enums.AccountStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public class ProductResponse {

    private Long id;
    private Long brandId;
    private String brandName;
    private String name;
    private String category;
    private Integer volumeMl;
    private String eanBarcode;
    private BigDecimal purchasePrice;
    private BigDecimal mrpPrice;
    private Integer lowStockThreshold;
    private int effectiveLowStockThreshold;
    private long availableQuantity;
    private long soldQuantity;
    private long damagedQuantity;
    private boolean lowStock;
    private AccountStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static ProductResponse fromEntity(
            Product p,
            long availableQty,
            long soldQty,
            long damagedQty,
            int defaultThreshold,
            boolean includePurchasePrice) {
        ProductResponse dto = new ProductResponse();
        dto.id = p.getId();
        dto.brandId = p.getBrand().getId();
        dto.brandName = p.getBrand().getName();
        dto.name = p.getName();
        dto.category = p.getCategory();
        dto.volumeMl = p.getVolumeMl();
        dto.eanBarcode = p.getEanBarcode();
        dto.purchasePrice = includePurchasePrice ? p.getPurchasePrice() : null;
        dto.mrpPrice = p.getMrpPrice();
        dto.lowStockThreshold = p.getLowStockThreshold();
        dto.effectiveLowStockThreshold = p.getLowStockThreshold() != null
                ? p.getLowStockThreshold()
                : defaultThreshold;
        dto.availableQuantity = availableQty;
        dto.soldQuantity = soldQty;
        dto.damagedQuantity = damagedQty;
        dto.lowStock = p.getStatus() == AccountStatus.ACTIVE && availableQty <= dto.effectiveLowStockThreshold;
        dto.status = p.getStatus();
        dto.createdAt = p.getCreatedAt();
        dto.updatedAt = p.getUpdatedAt();
        return dto;
    }

    public Long getId() {
        return id;
    }

    public Long getBrandId() {
        return brandId;
    }

    public String getBrandName() {
        return brandName;
    }

    public String getName() {
        return name;
    }

    public String getCategory() {
        return category;
    }

    public Integer getVolumeMl() {
        return volumeMl;
    }

    public String getEanBarcode() {
        return eanBarcode;
    }

    public BigDecimal getPurchasePrice() {
        return purchasePrice;
    }

    public BigDecimal getMrpPrice() {
        return mrpPrice;
    }

    public Integer getLowStockThreshold() {
        return lowStockThreshold;
    }

    public int getEffectiveLowStockThreshold() {
        return effectiveLowStockThreshold;
    }

    public long getAvailableQuantity() {
        return availableQuantity;
    }

    public long getSoldQuantity() {
        return soldQuantity;
    }

    public long getDamagedQuantity() {
        return damagedQuantity;
    }

    public boolean isLowStock() {
        return lowStock;
    }

    public AccountStatus getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
