package com.wineshop.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "day_closings")
public class DayClosing {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "closing_date", nullable = false, unique = true)
    private LocalDate closingDate;

    @Column(name = "opening_cash", nullable = false, precision = 12, scale = 2)
    private BigDecimal openingCash = BigDecimal.ZERO;

    @Column(name = "expected_cash", nullable = false, precision = 12, scale = 2)
    private BigDecimal expectedCash = BigDecimal.ZERO;

    @Column(name = "expected_upi", nullable = false, precision = 12, scale = 2)
    private BigDecimal expectedUpi = BigDecimal.ZERO;

    @Column(name = "expected_card", nullable = false, precision = 12, scale = 2)
    private BigDecimal expectedCard = BigDecimal.ZERO;

    @Column(name = "counted_cash", nullable = false, precision = 12, scale = 2)
    private BigDecimal countedCash = BigDecimal.ZERO;

    @Column(name = "settled_upi", nullable = false, precision = 12, scale = 2)
    private BigDecimal settledUpi = BigDecimal.ZERO;

    @Column(name = "settled_card", nullable = false, precision = 12, scale = 2)
    private BigDecimal settledCard = BigDecimal.ZERO;

    @Column(name = "cash_variance", nullable = false, precision = 12, scale = 2)
    private BigDecimal cashVariance = BigDecimal.ZERO;

    @Column(name = "upi_variance", nullable = false, precision = 12, scale = 2)
    private BigDecimal upiVariance = BigDecimal.ZERO;

    @Column(name = "card_variance", nullable = false, precision = 12, scale = 2)
    private BigDecimal cardVariance = BigDecimal.ZERO;

    @Column(name = "total_refunds", nullable = false, precision = 12, scale = 2)
    private BigDecimal totalRefunds = BigDecimal.ZERO;

    @Column(name = "notes", length = 500)
    private String notes;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "closed_by", nullable = false)
    private User closedBy;

    @Column(name = "closed_at", nullable = false)
    private LocalDateTime closedAt;

    public DayClosing() {
    }

    @PrePersist
    public void onCreate() {
        if (this.closedAt == null) {
            this.closedAt = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDate getClosingDate() {
        return closingDate;
    }

    public void setClosingDate(LocalDate closingDate) {
        this.closingDate = closingDate;
    }

    public BigDecimal getOpeningCash() {
        return openingCash;
    }

    public void setOpeningCash(BigDecimal openingCash) {
        this.openingCash = openingCash;
    }

    public BigDecimal getExpectedCash() {
        return expectedCash;
    }

    public void setExpectedCash(BigDecimal expectedCash) {
        this.expectedCash = expectedCash;
    }

    public BigDecimal getExpectedUpi() {
        return expectedUpi;
    }

    public void setExpectedUpi(BigDecimal expectedUpi) {
        this.expectedUpi = expectedUpi;
    }

    public BigDecimal getExpectedCard() {
        return expectedCard;
    }

    public void setExpectedCard(BigDecimal expectedCard) {
        this.expectedCard = expectedCard;
    }

    public BigDecimal getCountedCash() {
        return countedCash;
    }

    public void setCountedCash(BigDecimal countedCash) {
        this.countedCash = countedCash;
    }

    public BigDecimal getSettledUpi() {
        return settledUpi;
    }

    public void setSettledUpi(BigDecimal settledUpi) {
        this.settledUpi = settledUpi;
    }

    public BigDecimal getSettledCard() {
        return settledCard;
    }

    public void setSettledCard(BigDecimal settledCard) {
        this.settledCard = settledCard;
    }

    public BigDecimal getCashVariance() {
        return cashVariance;
    }

    public void setCashVariance(BigDecimal cashVariance) {
        this.cashVariance = cashVariance;
    }

    public BigDecimal getUpiVariance() {
        return upiVariance;
    }

    public void setUpiVariance(BigDecimal upiVariance) {
        this.upiVariance = upiVariance;
    }

    public BigDecimal getCardVariance() {
        return cardVariance;
    }

    public void setCardVariance(BigDecimal cardVariance) {
        this.cardVariance = cardVariance;
    }

    public BigDecimal getTotalRefunds() {
        return totalRefunds;
    }

    public void setTotalRefunds(BigDecimal totalRefunds) {
        this.totalRefunds = totalRefunds;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public User getClosedBy() {
        return closedBy;
    }

    public void setClosedBy(User closedBy) {
        this.closedBy = closedBy;
    }

    public LocalDateTime getClosedAt() {
        return closedAt;
    }

    public void setClosedAt(LocalDateTime closedAt) {
        this.closedAt = closedAt;
    }
}
