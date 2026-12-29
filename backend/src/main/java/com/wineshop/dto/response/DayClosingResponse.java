package com.wineshop.dto.response;

import com.wineshop.entity.DayClosing;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class DayClosingResponse {

    private Long id;
    private LocalDate closingDate;
    private BigDecimal openingCash;
    private BigDecimal expectedCash;
    private BigDecimal expectedUpi;
    private BigDecimal expectedCard;
    private BigDecimal countedCash;
    private BigDecimal settledUpi;
    private BigDecimal settledCard;
    private BigDecimal cashVariance;
    private BigDecimal upiVariance;
    private BigDecimal cardVariance;
    private BigDecimal totalRefunds;
    private String notes;
    private String closedByName;
    private LocalDateTime closedAt;

    public static DayClosingResponse fromEntity(DayClosing d) {
        DayClosingResponse r = new DayClosingResponse();
        r.id = d.getId();
        r.closingDate = d.getClosingDate();
        r.openingCash = d.getOpeningCash();
        r.expectedCash = d.getExpectedCash();
        r.expectedUpi = d.getExpectedUpi();
        r.expectedCard = d.getExpectedCard();
        r.countedCash = d.getCountedCash();
        r.settledUpi = d.getSettledUpi();
        r.settledCard = d.getSettledCard();
        r.cashVariance = d.getCashVariance();
        r.upiVariance = d.getUpiVariance();
        r.cardVariance = d.getCardVariance();
        r.totalRefunds = d.getTotalRefunds();
        r.notes = d.getNotes();
        r.closedByName = d.getClosedBy().getFullName();
        r.closedAt = d.getClosedAt();
        return r;
    }

    public Long getId() { return id; }
    public LocalDate getClosingDate() { return closingDate; }
    public BigDecimal getOpeningCash() { return openingCash; }
    public BigDecimal getExpectedCash() { return expectedCash; }
    public BigDecimal getExpectedUpi() { return expectedUpi; }
    public BigDecimal getExpectedCard() { return expectedCard; }
    public BigDecimal getCountedCash() { return countedCash; }
    public BigDecimal getSettledUpi() { return settledUpi; }
    public BigDecimal getSettledCard() { return settledCard; }
    public BigDecimal getCashVariance() { return cashVariance; }
    public BigDecimal getUpiVariance() { return upiVariance; }
    public BigDecimal getCardVariance() { return cardVariance; }
    public BigDecimal getTotalRefunds() { return totalRefunds; }
    public String getNotes() { return notes; }
    public String getClosedByName() { return closedByName; }
    public LocalDateTime getClosedAt() { return closedAt; }
}
