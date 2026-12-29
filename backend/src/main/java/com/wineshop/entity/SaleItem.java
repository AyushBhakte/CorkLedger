package com.wineshop.entity;

import com.wineshop.entity.enums.SaleItemStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "sale_items")
public class SaleItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sale_id", nullable = false)
    private Sale sale;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bottle_id")
    private Bottle bottle;

    /** Set to bottle.id while itemStatus=SOLD, cleared to NULL on return so a returned bottle can be resold. */
    @Column(name = "active_bottle_id", unique = true)
    private Long activeBottleId;

    @Column(name = "quantity", nullable = false)
    private Integer quantity = 1;

    @Column(name = "unit_purchase_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPurchasePrice = BigDecimal.ZERO;

    @Column(name = "unit_mrp", nullable = false, precision = 10, scale = 2)
    private BigDecimal unitMrp;

    @Column(name = "unit_base_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal unitBasePrice;

    @Column(name = "unit_tax_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal unitTaxAmount;

    @Enumerated(EnumType.STRING)
    @Column(name = "item_status", nullable = false, columnDefinition = "ENUM('SOLD','RETURNED','DAMAGED_RETURN')")
    private SaleItemStatus itemStatus = SaleItemStatus.SOLD;

    @Column(name = "returned_at")
    private LocalDateTime returnedAt;

    public SaleItem() {
    }

    public BigDecimal getLineMrp() {
        return unitMrp.multiply(BigDecimal.valueOf(quantity == null ? 1 : quantity));
    }

    public BigDecimal getLineCost() {
        return unitPurchasePrice.multiply(BigDecimal.valueOf(quantity == null ? 1 : quantity));
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Sale getSale() {
        return sale;
    }

    public void setSale(Sale sale) {
        this.sale = sale;
    }

    public Product getProduct() {
        return product;
    }

    public void setProduct(Product product) {
        this.product = product;
    }

    public Bottle getBottle() {
        return bottle;
    }

    public void setBottle(Bottle bottle) {
        this.bottle = bottle;
    }

    public Long getActiveBottleId() {
        return activeBottleId;
    }

    public void setActiveBottleId(Long activeBottleId) {
        this.activeBottleId = activeBottleId;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public BigDecimal getUnitPurchasePrice() {
        return unitPurchasePrice;
    }

    public void setUnitPurchasePrice(BigDecimal unitPurchasePrice) {
        this.unitPurchasePrice = unitPurchasePrice;
    }

    public BigDecimal getUnitMrp() {
        return unitMrp;
    }

    public void setUnitMrp(BigDecimal unitMrp) {
        this.unitMrp = unitMrp;
    }

    public BigDecimal getUnitBasePrice() {
        return unitBasePrice;
    }

    public void setUnitBasePrice(BigDecimal unitBasePrice) {
        this.unitBasePrice = unitBasePrice;
    }

    public BigDecimal getUnitTaxAmount() {
        return unitTaxAmount;
    }

    public void setUnitTaxAmount(BigDecimal unitTaxAmount) {
        this.unitTaxAmount = unitTaxAmount;
    }

    public SaleItemStatus getItemStatus() {
        return itemStatus;
    }

    public void setItemStatus(SaleItemStatus itemStatus) {
        this.itemStatus = itemStatus;
    }

    public LocalDateTime getReturnedAt() {
        return returnedAt;
    }

    public void setReturnedAt(LocalDateTime returnedAt) {
        this.returnedAt = returnedAt;
    }
}
