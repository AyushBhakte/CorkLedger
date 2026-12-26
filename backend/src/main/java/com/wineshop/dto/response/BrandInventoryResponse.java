package com.wineshop.dto.response;

import java.math.BigDecimal;

public class BrandInventoryResponse {

    private Long brandId;
    private String brandName;
    private long availableCount;
    private long soldCount;
    private long damagedCount;
    private long totalCount;

    public BrandInventoryResponse(
            Long brandId, String brandName, long availableCount, long soldCount, long damagedCount) {
        this.brandId = brandId;
        this.brandName = brandName;
        this.availableCount = availableCount;
        this.soldCount = soldCount;
        this.damagedCount = damagedCount;
        this.totalCount = availableCount + soldCount + damagedCount;
    }

    public Long getBrandId() {
        return brandId;
    }

    public String getBrandName() {
        return brandName;
    }

    public long getAvailableCount() {
        return availableCount;
    }

    public long getSoldCount() {
        return soldCount;
    }

    public long getDamagedCount() {
        return damagedCount;
    }

    public long getTotalCount() {
        return totalCount;
    }
}
