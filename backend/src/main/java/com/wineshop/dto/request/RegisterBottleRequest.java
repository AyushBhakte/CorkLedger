package com.wineshop.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class RegisterBottleRequest {

    @NotNull(message = "Product is required.")
    private Long productId;

    @NotBlank(message = "QR code is required.")
    @Size(max = 150, message = "QR code must be at most 150 characters.")
    private String qrCode;

    @Size(max = 255)
    private String note;

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public String getQrCode() {
        return qrCode;
    }

    public void setQrCode(String qrCode) {
        this.qrCode = qrCode;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }
}
