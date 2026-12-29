package com.wineshop.dto.response;

import com.wineshop.entity.Product;
import com.wineshop.entity.StockMovement;
import com.wineshop.entity.enums.MovementType;
import java.time.LocalDateTime;

public class StockMovementResponse {

    private Long id;
    private Long bottleId;
    private Long productId;
    private String qrCode;
    private int quantity;
    private String brandName;
    private String productName;
    private Integer volumeMl;
    private MovementType movementType;
    private String invoiceNumber;
    private String performedByName;
    private String note;
    private LocalDateTime createdAt;

    public static StockMovementResponse fromEntity(StockMovement m) {
        StockMovementResponse dto = new StockMovementResponse();
        dto.id = m.getId();
        Product p = m.getProduct() != null
                ? m.getProduct()
                : (m.getBottle() != null ? m.getBottle().getProduct() : null);
        dto.bottleId = m.getBottle() != null ? m.getBottle().getId() : null;
        dto.productId = p != null ? p.getId() : null;
        dto.qrCode = m.getBottle() != null ? m.getBottle().getQrCode() : (p != null ? p.getEanBarcode() : null);
        dto.quantity = m.getQuantity() == null ? 1 : m.getQuantity();
        dto.brandName = p != null ? p.getBrand().getName() : "";
        dto.productName = p != null ? p.getName() : "";
        dto.volumeMl = p != null ? p.getVolumeMl() : 0;
        dto.movementType = m.getMovementType();
        dto.invoiceNumber = m.getSale() != null ? m.getSale().getInvoiceNumber() : null;
        dto.performedByName = m.getPerformedBy().getFullName();
        dto.note = m.getNote();
        dto.createdAt = m.getCreatedAt();
        return dto;
    }

    public Long getId() { return id; }
    public Long getBottleId() { return bottleId; }
    public Long getProductId() { return productId; }
    public String getQrCode() { return qrCode; }
    public int getQuantity() { return quantity; }
    public String getBrandName() { return brandName; }
    public String getProductName() { return productName; }
    public Integer getVolumeMl() { return volumeMl; }
    public MovementType getMovementType() { return movementType; }
    public String getInvoiceNumber() { return invoiceNumber; }
    public String getPerformedByName() { return performedByName; }
    public String getNote() { return note; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
