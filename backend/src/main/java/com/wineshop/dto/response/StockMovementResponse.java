package com.wineshop.dto.response;

import com.wineshop.entity.StockMovement;
import com.wineshop.entity.enums.MovementType;
import java.time.LocalDateTime;

public class StockMovementResponse {

    private Long id;
    private Long bottleId;
    private String qrCode;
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
        dto.bottleId = m.getBottle().getId();
        dto.qrCode = m.getBottle().getQrCode();
        dto.brandName = m.getBottle().getProduct().getBrand().getName();
        dto.productName = m.getBottle().getProduct().getName();
        dto.volumeMl = m.getBottle().getProduct().getVolumeMl();
        dto.movementType = m.getMovementType();
        dto.invoiceNumber = m.getSale() != null ? m.getSale().getInvoiceNumber() : null;
        dto.performedByName = m.getPerformedBy().getFullName();
        dto.note = m.getNote();
        dto.createdAt = m.getCreatedAt();
        return dto;
    }

    public Long getId() {
        return id;
    }

    public Long getBottleId() {
        return bottleId;
    }

    public String getQrCode() {
        return qrCode;
    }

    public String getBrandName() {
        return brandName;
    }

    public String getProductName() {
        return productName;
    }

    public Integer getVolumeMl() {
        return volumeMl;
    }

    public MovementType getMovementType() {
        return movementType;
    }

    public String getInvoiceNumber() {
        return invoiceNumber;
    }

    public String getPerformedByName() {
        return performedByName;
    }

    public String getNote() {
        return note;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
