package com.wineshop.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public class ShopSettingsRequest {

    @NotBlank(message = "Shop name is required.")
    @Size(max = 150)
    private String shopName;

    @NotBlank(message = "Shop address is required.")
    @Size(max = 300)
    private String address;

    @Size(max = 20)
    private String phone;

    @Size(max = 100)
    private String exciseLicenseNo;

    @Size(max = 50)
    private String taxId;

    @NotNull(message = "Tax rate percent is required.")
    @DecimalMin(value = "0.00", message = "Tax rate cannot be negative.")
    @DecimalMax(value = "99.99", message = "Tax rate must be less than 100%.")
    private BigDecimal taxRatePercent;

    @NotBlank(message = "Invoice prefix is required.")
    @Size(max = 15)
    private String invoicePrefix;

    @NotNull(message = "Default low-stock threshold is required.")
    @Min(value = 0, message = "Low-stock threshold cannot be negative.")
    private Integer defaultLowStockThreshold;

    public String getShopName() {
        return shopName;
    }

    public void setShopName(String shopName) {
        this.shopName = shopName;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getExciseLicenseNo() {
        return exciseLicenseNo;
    }

    public void setExciseLicenseNo(String exciseLicenseNo) {
        this.exciseLicenseNo = exciseLicenseNo;
    }

    public String getTaxId() {
        return taxId;
    }

    public void setTaxId(String taxId) {
        this.taxId = taxId;
    }

    public BigDecimal getTaxRatePercent() {
        return taxRatePercent;
    }

    public void setTaxRatePercent(BigDecimal taxRatePercent) {
        this.taxRatePercent = taxRatePercent;
    }

    public String getInvoicePrefix() {
        return invoicePrefix;
    }

    public void setInvoicePrefix(String invoicePrefix) {
        this.invoicePrefix = invoicePrefix;
    }

    public Integer getDefaultLowStockThreshold() {
        return defaultLowStockThreshold;
    }

    public void setDefaultLowStockThreshold(Integer defaultLowStockThreshold) {
        this.defaultLowStockThreshold = defaultLowStockThreshold;
    }
}
