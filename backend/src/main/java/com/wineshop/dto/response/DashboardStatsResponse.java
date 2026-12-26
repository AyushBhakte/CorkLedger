package com.wineshop.dto.response;

import java.math.BigDecimal;

public class DashboardStatsResponse {

    private long totalBrands;
    private long totalProducts;
    private long totalPhysicalBottles;
    private long totalBottlesSold;
    private long totalBottlesAvailable;
    private long totalBottlesDamaged;
    private BigDecimal todaySales;
    private long todayBottlesSold;
    private BigDecimal monthlySales;
    private long monthlyBottlesSold;
    private BigDecimal totalRevenue;
    private long lowStockCount;

    public long getTotalBrands() {
        return totalBrands;
    }

    public void setTotalBrands(long totalBrands) {
        this.totalBrands = totalBrands;
    }

    public long getTotalProducts() {
        return totalProducts;
    }

    public void setTotalProducts(long totalProducts) {
        this.totalProducts = totalProducts;
    }

    public long getTotalPhysicalBottles() {
        return totalPhysicalBottles;
    }

    public void setTotalPhysicalBottles(long totalPhysicalBottles) {
        this.totalPhysicalBottles = totalPhysicalBottles;
    }

    public long getTotalBottlesSold() {
        return totalBottlesSold;
    }

    public void setTotalBottlesSold(long totalBottlesSold) {
        this.totalBottlesSold = totalBottlesSold;
    }

    public long getTotalBottlesAvailable() {
        return totalBottlesAvailable;
    }

    public void setTotalBottlesAvailable(long totalBottlesAvailable) {
        this.totalBottlesAvailable = totalBottlesAvailable;
    }

    public long getTotalBottlesDamaged() {
        return totalBottlesDamaged;
    }

    public void setTotalBottlesDamaged(long totalBottlesDamaged) {
        this.totalBottlesDamaged = totalBottlesDamaged;
    }

    public BigDecimal getTodaySales() {
        return todaySales;
    }

    public void setTodaySales(BigDecimal todaySales) {
        this.todaySales = todaySales;
    }

    public long getTodayBottlesSold() {
        return todayBottlesSold;
    }

    public void setTodayBottlesSold(long todayBottlesSold) {
        this.todayBottlesSold = todayBottlesSold;
    }

    public BigDecimal getMonthlySales() {
        return monthlySales;
    }

    public void setMonthlySales(BigDecimal monthlySales) {
        this.monthlySales = monthlySales;
    }

    public long getMonthlyBottlesSold() {
        return monthlyBottlesSold;
    }

    public void setMonthlyBottlesSold(long monthlyBottlesSold) {
        this.monthlyBottlesSold = monthlyBottlesSold;
    }

    public BigDecimal getTotalRevenue() {
        return totalRevenue;
    }

    public void setTotalRevenue(BigDecimal totalRevenue) {
        this.totalRevenue = totalRevenue;
    }

    public long getLowStockCount() {
        return lowStockCount;
    }

    public void setLowStockCount(long lowStockCount) {
        this.lowStockCount = lowStockCount;
    }
}
