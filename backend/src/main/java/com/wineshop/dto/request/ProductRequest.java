package com.wineshop.dto.request;

import com.wineshop.entity.enums.TrackingMode;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public class ProductRequest {

    @NotNull(message = "Brand is required.")
    private Long brandId;

    @NotBlank(message = "Product name is required.")
    @Size(max = 150)
    private String name;

    @NotBlank(message = "Category is required.")
    @Size(max = 50)
    private String category;

    @NotNull(message = "Bottle volume (ml) is required.")
    @Positive(message = "Bottle volume must be greater than 0.")
    private Integer volumeMl;

    @Size(max = 50)
    private String eanBarcode;

    private TrackingMode trackingMode = TrackingMode.QR_UNIT;

    @Min(value = 0, message = "Bulk stock quantity cannot be negative.")
    private Integer bulkQuantity = 0;

    @NotNull(message = "Purchase price is required.")
    @DecimalMin(value = "0.00", message = "Purchase price cannot be negative.")
    @Digits(integer = 8, fraction = 2, message = "Price is too large or has more than 2 decimals.")
    private BigDecimal purchasePrice;

    @NotNull(message = "MRP selling price is required.")
    @DecimalMin(value = "0.01", message = "MRP selling price must be greater than 0.")
    @Digits(integer = 8, fraction = 2, message = "Price is too large or has more than 2 decimals.")
    private BigDecimal mrpPrice;

    @Min(value = 0, message = "Low-stock threshold cannot be negative.")
    private Integer lowStockThreshold;

    public Long getBrandId() {
        return brandId;
    }

    public void setBrandId(Long brandId) {
        this.brandId = brandId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public Integer getVolumeMl() {
        return volumeMl;
    }

    public void setVolumeMl(Integer volumeMl) {
        this.volumeMl = volumeMl;
    }

    public String getEanBarcode() {
        return eanBarcode;
    }

    public void setEanBarcode(String eanBarcode) {
        this.eanBarcode = eanBarcode;
    }

    public TrackingMode getTrackingMode() {
        return trackingMode;
    }

    public void setTrackingMode(TrackingMode trackingMode) {
        this.trackingMode = trackingMode;
    }

    public Integer getBulkQuantity() {
        return bulkQuantity;
    }

    public void setBulkQuantity(Integer bulkQuantity) {
        this.bulkQuantity = bulkQuantity;
    }

    public BigDecimal getPurchasePrice() {
        return purchasePrice;
    }

    public void setPurchasePrice(BigDecimal purchasePrice) {
        this.purchasePrice = purchasePrice;
    }

    public BigDecimal getMrpPrice() {
        return mrpPrice;
    }

    public void setMrpPrice(BigDecimal mrpPrice) {
        this.mrpPrice = mrpPrice;
    }

    public Integer getLowStockThreshold() {
        return lowStockThreshold;
    }

    public void setLowStockThreshold(Integer lowStockThreshold) {
        this.lowStockThreshold = lowStockThreshold;
    }
}
