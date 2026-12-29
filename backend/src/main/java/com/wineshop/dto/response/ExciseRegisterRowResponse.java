package com.wineshop.dto.response;

import java.math.BigDecimal;

public class ExciseRegisterRowResponse {

    private Long productId;
    private String brandName;
    private String productName;
    private String category;
    private int volumeMl;
    private long openingStock;
    private long receivedIn;
    private long sold;
    private long returned;
    private long damaged;
    private long closingStock;
    private BigDecimal closingBulkLiters;

    public ExciseRegisterRowResponse(
            Long productId, String brandName, String productName, String category, int volumeMl,
            long openingStock, long receivedIn, long sold, long returned, long damaged,
            long closingStock, BigDecimal closingBulkLiters) {
        this.productId = productId;
        this.brandName = brandName;
        this.productName = productName;
        this.category = category;
        this.volumeMl = volumeMl;
        this.openingStock = openingStock;
        this.receivedIn = receivedIn;
        this.sold = sold;
        this.returned = returned;
        this.damaged = damaged;
        this.closingStock = closingStock;
        this.closingBulkLiters = closingBulkLiters;
    }

    public Long getProductId() { return productId; }
    public String getBrandName() { return brandName; }
    public String getProductName() { return productName; }
    public String getCategory() { return category; }
    public int getVolumeMl() { return volumeMl; }
    public long getOpeningStock() { return openingStock; }
    public long getReceivedIn() { return receivedIn; }
    public long getSold() { return sold; }
    public long getReturned() { return returned; }
    public long getDamaged() { return damaged; }
    public long getClosingStock() { return closingStock; }
    public BigDecimal getClosingBulkLiters() { return closingBulkLiters; }
}
