package com.wineshop.dto.response;

import com.wineshop.entity.ShopSettings;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public class ShopSettingsResponse {

    private String shopName;
    private String address;
    private String phone;
    private String exciseLicenseNo;
    private String taxId;
    private BigDecimal taxRatePercent;
    private String invoicePrefix;
    private Integer defaultLowStockThreshold;
    private LocalDateTime updatedAt;

    public static ShopSettingsResponse fromEntity(ShopSettings s) {
        ShopSettingsResponse dto = new ShopSettingsResponse();
        dto.shopName = s.getShopName();
        dto.address = s.getAddress();
        dto.phone = s.getPhone();
        dto.exciseLicenseNo = s.getExciseLicenseNo();
        dto.taxId = s.getTaxId();
        dto.taxRatePercent = s.getTaxRatePercent();
        dto.invoicePrefix = s.getInvoicePrefix();
        dto.defaultLowStockThreshold = s.getDefaultLowStockThreshold();
        dto.updatedAt = s.getUpdatedAt();
        return dto;
    }

    public String getShopName() {
        return shopName;
    }

    public String getAddress() {
        return address;
    }

    public String getPhone() {
        return phone;
    }

    public String getExciseLicenseNo() {
        return exciseLicenseNo;
    }

    public String getTaxId() {
        return taxId;
    }

    public BigDecimal getTaxRatePercent() {
        return taxRatePercent;
    }

    public String getInvoicePrefix() {
        return invoicePrefix;
    }

    public Integer getDefaultLowStockThreshold() {
        return defaultLowStockThreshold;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
