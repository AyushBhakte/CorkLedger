package com.wineshop.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class TaxCalculatorTest {

    @Test
    void zeroTaxReturnsExactMrp() {
        TaxCalculator.TaxBreakdown b = TaxCalculator.calculateInclusive(
                new BigDecimal("1200.00"), new BigDecimal("0.00"));
        assertEquals(new BigDecimal("1200.00"), b.getMrp());
        assertEquals(new BigDecimal("1200.00"), b.getBasePrice());
        assertEquals(new BigDecimal("0.00"), b.getTaxAmount());
    }

    @Test
    void inclusiveTwentyPercentSplitsAccurately() {
        TaxCalculator.TaxBreakdown b = TaxCalculator.calculateInclusive(
                new BigDecimal("1200.00"), new BigDecimal("20.00"));
        assertEquals(new BigDecimal("1200.00"), b.getMrp());
        assertEquals(new BigDecimal("1000.00"), b.getBasePrice());
        assertEquals(new BigDecimal("200.00"), b.getTaxAmount());
        assertEquals(b.getMrp(), b.getBasePrice().add(b.getTaxAmount()));
    }

    @Test
    void oddAmountGuaranteesBasePlusTaxEqualsMrp() {
        TaxCalculator.TaxBreakdown b = TaxCalculator.calculateInclusive(
                new BigDecimal("999.00"), new BigDecimal("18.00"));
        assertEquals(b.getMrp(), b.getBasePrice().add(b.getTaxAmount()));
    }
}
