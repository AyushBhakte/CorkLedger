package com.wineshop.dto.response;

public class QrCheckResponse {

    private String qrCode;
    private boolean exists;
    private String message;

    public QrCheckResponse(String qrCode, boolean exists, String message) {
        this.qrCode = qrCode;
        this.exists = exists;
        this.message = message;
    }

    public String getQrCode() {
        return qrCode;
    }

    public boolean isExists() {
        return exists;
    }

    public String getMessage() {
        return message;
    }
}
