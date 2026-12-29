package com.wineshop.dto.request;

import com.wineshop.entity.enums.ReturnCondition;
import com.wineshop.entity.enums.ReturnRequestType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class ReturnRequestCreateDto {

    @NotNull(message = "Sale ID is required.")
    private Long saleId;

    private Long saleItemId;

    @NotNull(message = "Request type is required.")
    private ReturnRequestType requestType;

    private ReturnCondition conditionType = ReturnCondition.RESELLABLE;

    @NotBlank(message = "Reason is required.")
    @Size(max = 255)
    private String reason;

    public Long getSaleId() { return saleId; }
    public void setSaleId(Long saleId) { this.saleId = saleId; }
    public Long getSaleItemId() { return saleItemId; }
    public void setSaleItemId(Long saleItemId) { this.saleItemId = saleItemId; }
    public ReturnRequestType getRequestType() { return requestType; }
    public void setRequestType(ReturnRequestType requestType) { this.requestType = requestType; }
    public ReturnCondition getConditionType() { return conditionType; }
    public void setConditionType(ReturnCondition conditionType) { this.conditionType = conditionType; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
}
