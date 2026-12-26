package com.wineshop.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "sale_items")
public class SaleItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sale_id", nullable = false)
    private Sale sale;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bottle_id", nullable = false, unique = true)
    private Bottle bottle;

    @Column(name = "unit_mrp", nullable = false, precision = 10, scale = 2)
    private BigDecimal unitMrp;

    @Column(name = "unit_base_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal unitBasePrice;

    @Column(name = "unit_tax_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal unitTaxAmount;

    public SaleItem() {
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

    public Bottle getBottle() {
        return bottle;
    }

    public void setBottle(Bottle bottle) {
        this.bottle = bottle;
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
}
