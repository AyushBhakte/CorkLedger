package com.wineshop.dto.request;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public class BulkRegisterBottleRequest {

    @NotNull(message = "Product is required.")
    private Long productId;

    @NotEmpty(message = "At least one QR code is required.")
    @Size(max = 500, message = "Register at most 500 bottles at once.")
    private List<String> qrCodes;

    @Size(max = 255)
    private String note;

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public List<String> getQrCodes() {
        return qrCodes;
    }

    public void setQrCodes(List<String> qrCodes) {
        this.qrCodes = qrCodes;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }
}
