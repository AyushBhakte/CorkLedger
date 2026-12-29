package com.wineshop.dto.response;

import com.wineshop.entity.enums.TrackingMode;
import java.math.BigDecimal;

/** Returned by POS lookup when scanning either a unique QR bottle OR a bulk barcode product (e.g. beer). */
public class SaleLookupResponse {

    private TrackingMode trackingMode;
    private Long bottleId;
    private String qrCode;
    private Long productId;
    private String eanBarcode;
    private String brandName;
    private String productName;
    private Integer volumeMl;
    private BigDecimal mrpPrice;
    private long availableQuantity;

    public static SaleLookupResponse forQrBottle(BottleResponse b) {
        SaleLookupResponse r = new SaleLookupResponse();
        r.trackingMode = TrackingMode.QR_UNIT;
        r.bottleId = b.getId();
        r.qrCode = b.getQrCode();
        r.productId = b.getProductId();
        r.brandName = b.getBrandName();
        r.productName = b.getProductName();
        r.volumeMl = b.getVolumeMl();
        r.mrpPrice = b.getMrpPrice();
        r.availableQuantity = 1;
        return r;
    }

    public static SaleLookupResponse forBulkProduct(ProductResponse p) {
        SaleLookupResponse r = new SaleLookupResponse();
        r.trackingMode = TrackingMode.BULK_BARCODE;
        r.productId = p.getId();
        r.eanBarcode = p.getEanBarcode();
        r.brandName = p.getBrandName();
        r.productName = p.getName();
        r.volumeMl = p.getVolumeMl();
        r.mrpPrice = p.getMrpPrice();
        r.availableQuantity = p.getAvailableQuantity();
        return r;
    }

    public TrackingMode getTrackingMode() { return trackingMode; }
    public Long getBottleId() { return bottleId; }
    public String getQrCode() { return qrCode; }
    public Long getProductId() { return productId; }
    public String getEanBarcode() { return eanBarcode; }
    public String getBrandName() { return brandName; }
    public String getProductName() { return productName; }
    public Integer getVolumeMl() { return volumeMl; }
    public BigDecimal getMrpPrice() { return mrpPrice; }
    public long getAvailableQuantity() { return availableQuantity; }
}
