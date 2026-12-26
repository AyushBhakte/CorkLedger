package com.wineshop.dto.response;

import java.math.BigDecimal;
import java.util.List;

public class SellerDashboardResponse {

    private long totalAvailableBottles;
    private BigDecimal todayPersonalSales;
    private long todayPersonalBottles;
    private long todayPersonalTransactions;
    private List<SaleResponse> recentTransactions;

    public long getTotalAvailableBottles() {
        return totalAvailableBottles;
    }

    public void setTotalAvailableBottles(long totalAvailableBottles) {
        this.totalAvailableBottles = totalAvailableBottles;
    }

    public BigDecimal getTodayPersonalSales() {
        return todayPersonalSales;
    }

    public void setTodayPersonalSales(BigDecimal todayPersonalSales) {
        this.todayPersonalSales = todayPersonalSales;
    }

    public long getTodayPersonalBottles() {
        return todayPersonalBottles;
    }

    public void setTodayPersonalBottles(long todayPersonalBottles) {
        this.todayPersonalBottles = todayPersonalBottles;
    }

    public long getTodayPersonalTransactions() {
        return todayPersonalTransactions;
    }

    public void setTodayPersonalTransactions(long todayPersonalTransactions) {
        this.todayPersonalTransactions = todayPersonalTransactions;
    }

    public List<SaleResponse> getRecentTransactions() {
        return recentTransactions;
    }

    public void setRecentTransactions(List<SaleResponse> recentTransactions) {
        this.recentTransactions = recentTransactions;
    }
}
