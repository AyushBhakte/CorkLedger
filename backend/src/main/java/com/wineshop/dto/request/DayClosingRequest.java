package com.wineshop.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public class DayClosingRequest {

    @NotNull(message = "Closing date is required.")
    private LocalDate closingDate;

    @NotNull(message = "Opening cash is required.")
    @DecimalMin(value = "0.00", message = "Opening cash cannot be negative.")
    private BigDecimal openingCash = BigDecimal.ZERO;

    @NotNull(message = "Counted drawer cash is required.")
    @DecimalMin(value = "0.00", message = "Counted cash cannot be negative.")
    private BigDecimal countedCash = BigDecimal.ZERO;

    @NotNull(message = "Settled UPI amount is required.")
    @DecimalMin(value = "0.00", message = "Settled UPI cannot be negative.")
    private BigDecimal settledUpi = BigDecimal.ZERO;

    @NotNull(message = "Settled Card amount is required.")
    @DecimalMin(value = "0.00", message = "Settled Card cannot be negative.")
    private BigDecimal settledCard = BigDecimal.ZERO;

    @Size(max = 500)
    private String notes;

    public LocalDate getClosingDate() { return closingDate; }
    public void setClosingDate(LocalDate closingDate) { this.closingDate = closingDate; }
    public BigDecimal getOpeningCash() { return openingCash; }
    public void setOpeningCash(BigDecimal openingCash) { this.openingCash = openingCash; }
    public BigDecimal getCountedCash() { return countedCash; }
    public void setCountedCash(BigDecimal countedCash) { this.countedCash = countedCash; }
    public BigDecimal getSettledUpi() { return settledUpi; }
    public void setSettledUpi(BigDecimal settledUpi) { this.settledUpi = settledUpi; }
    public BigDecimal getSettledCard() { return settledCard; }
    public void setSettledCard(BigDecimal settledCard) { this.settledCard = settledCard; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
