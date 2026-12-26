package com.wineshop.dto.response;

import java.math.BigDecimal;

public class SalesAggregateResponse {

    private Long id;
    private String label;
    private String secondaryLabel;
    private long quantitySold;
    private long transactionsCount;
    private BigDecimal totalRevenue;

    public SalesAggregateResponse(
            Long id,
            String label,
            String secondaryLabel,
            long quantitySold,
            long transactionsCount,
            BigDecimal totalRevenue) {
        this.id = id;
        this.label = label;
        this.secondaryLabel = secondaryLabel;
        this.quantitySold = quantitySold;
        this.transactionsCount = transactionsCount;
        this.totalRevenue = totalRevenue != null ? totalRevenue : BigDecimal.ZERO;
    }

    public Long getId() {
        return id;
    }

    public String getLabel() {
        return label;
    }

    public String getSecondaryLabel() {
        return secondaryLabel;
    }

    public long getQuantitySold() {
        return quantitySold;
    }

    public long getTransactionsCount() {
        return transactionsCount;
    }

    public BigDecimal getTotalRevenue() {
        return totalRevenue;
    }
}
