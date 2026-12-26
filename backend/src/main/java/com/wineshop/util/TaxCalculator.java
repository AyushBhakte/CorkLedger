package com.wineshop.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Computes tax-inclusive INR MRP breakdowns.
 * Guarantees basePrice + taxAmount == mrp to the exact paisa.
 */
public final class TaxCalculator {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private TaxCalculator() {
    }

    public static TaxBreakdown calculateInclusive(BigDecimal mrp, BigDecimal taxRatePercent) {
        BigDecimal safeMrp = mrp.setScale(2, RoundingMode.HALF_UP);
        BigDecimal safeRate = taxRatePercent == null
                ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : taxRatePercent.setScale(2, RoundingMode.HALF_UP);

        if (safeRate.compareTo(BigDecimal.ZERO) == 0) {
            return new TaxBreakdown(safeMrp, safeMrp, BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        }

        BigDecimal divisor = BigDecimal.ONE.add(safeRate.divide(HUNDRED, 6, RoundingMode.HALF_UP));
        BigDecimal base = safeMrp.divide(divisor, 2, RoundingMode.HALF_UP);
        BigDecimal tax = safeMrp.subtract(base).setScale(2, RoundingMode.HALF_UP);
        return new TaxBreakdown(safeMrp, base, tax);
    }

    public static class TaxBreakdown {
        private final BigDecimal mrp;
        private final BigDecimal basePrice;
        private final BigDecimal taxAmount;

        public TaxBreakdown(BigDecimal mrp, BigDecimal basePrice, BigDecimal taxAmount) {
            this.mrp = mrp;
            this.basePrice = basePrice;
            this.taxAmount = taxAmount;
        }

        public BigDecimal getMrp() {
            return mrp;
        }

        public BigDecimal getBasePrice() {
            return basePrice;
        }

        public BigDecimal getTaxAmount() {
            return taxAmount;
        }
    }
}
