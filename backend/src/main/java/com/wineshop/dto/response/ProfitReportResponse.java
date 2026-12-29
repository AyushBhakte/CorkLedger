package com.wineshop.dto.response;

import java.math.BigDecimal;
import java.util.List;

public class ProfitReportResponse {

    private String groupBy;
    private BigDecimal totalRevenue;
    private BigDecimal totalCost;
    private BigDecimal grossProfit;
    private BigDecimal marginPercent;
    private long totalUnits;
    private List<ProfitRow> rows;

    public ProfitReportResponse(
            String groupBy,
            BigDecimal totalRevenue,
            BigDecimal totalCost,
            BigDecimal grossProfit,
            BigDecimal marginPercent,
            long totalUnits,
            List<ProfitRow> rows) {
        this.groupBy = groupBy;
        this.totalRevenue = totalRevenue;
        this.totalCost = totalCost;
        this.grossProfit = grossProfit;
        this.marginPercent = marginPercent;
        this.totalUnits = totalUnits;
        this.rows = rows;
    }

    public String getGroupBy() { return groupBy; }
    public BigDecimal getTotalRevenue() { return totalRevenue; }
    public BigDecimal getTotalCost() { return totalCost; }
    public BigDecimal getGrossProfit() { return grossProfit; }
    public BigDecimal getMarginPercent() { return marginPercent; }
    public long getTotalUnits() { return totalUnits; }
    public List<ProfitRow> getRows() { return rows; }

    public static class ProfitRow {
        private String label;
        private long units;
        private BigDecimal revenue;
        private BigDecimal cost;
        private BigDecimal profit;
        private BigDecimal marginPercent;

        public ProfitRow(String label, long units, BigDecimal revenue, BigDecimal cost, BigDecimal profit, BigDecimal marginPercent) {
            this.label = label;
            this.units = units;
            this.revenue = revenue;
            this.cost = cost;
            this.profit = profit;
            this.marginPercent = marginPercent;
        }

        public String getLabel() { return label; }
        public long getUnits() { return units; }
        public BigDecimal getRevenue() { return revenue; }
        public BigDecimal getCost() { return cost; }
        public BigDecimal getProfit() { return profit; }
        public BigDecimal getMarginPercent() { return marginPercent; }
    }
}
