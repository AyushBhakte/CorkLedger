package com.wineshop.dto.response;

import java.math.BigDecimal;

public class ChartPointResponse {

    private String label;
    private BigDecimal revenue;
    private long bottlesSold;
    private long transactions;

    public ChartPointResponse(String label, BigDecimal revenue, long bottlesSold, long transactions) {
        this.label = label;
        this.revenue = revenue;
        this.bottlesSold = bottlesSold;
        this.transactions = transactions;
    }

    public String getLabel() {
        return label;
    }

    public BigDecimal getRevenue() {
        return revenue;
    }

    public long getBottlesSold() {
        return bottlesSold;
    }

    public long getTransactions() {
        return transactions;
    }
}
