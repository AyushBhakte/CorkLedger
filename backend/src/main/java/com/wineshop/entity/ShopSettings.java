package com.wineshop.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "shop_settings")
public class ShopSettings {

    @Id
    @Column(name = "id", nullable = false)
    private Integer id = 1;

    @Column(name = "shop_name", nullable = false, length = 150)
    private String shopName;

    @Column(name = "address", nullable = false, length = 300)
    private String address;

    @Column(name = "phone", length = 20)
    private String phone;

    @Column(name = "excise_license_no", length = 100)
    private String exciseLicenseNo;

    @Column(name = "tax_id", length = 50)
    private String taxId;

    @Column(name = "tax_rate_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal taxRatePercent = BigDecimal.ZERO.setScale(2);

    @Column(name = "invoice_prefix", nullable = false, length = 15)
    private String invoicePrefix = "INV";

    @Column(name = "default_low_stock_threshold", nullable = false)
    private Integer defaultLowStockThreshold = 5;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public ShopSettings() {
    }

    @PrePersist
    public void onCreate() {
        this.id = 1;
        this.updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    public void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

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

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
