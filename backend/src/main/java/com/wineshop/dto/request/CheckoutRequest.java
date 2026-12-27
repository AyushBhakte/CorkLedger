package com.wineshop.dto.request;

import com.wineshop.entity.enums.PaymentMethod;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public class CheckoutRequest {

    @NotEmpty(message = "Billing cart cannot be empty.")
    @Size(max = 200, message = "A bill can hold at most 200 bottles.")
    private List<String> qrCodes;

    @NotNull(message = "Payment method is required.")
    private PaymentMethod paymentMethod;

    public List<String> getQrCodes() {
        return qrCodes;
    }

    public void setQrCodes(List<String> qrCodes) {
        this.qrCodes = qrCodes;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(PaymentMethod paymentMethod) {
        this.paymentMethod = paymentMethod;
    }
}
