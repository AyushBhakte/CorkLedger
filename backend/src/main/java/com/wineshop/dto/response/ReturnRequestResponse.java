package com.wineshop.dto.response;

import com.wineshop.entity.ReturnRequest;
import com.wineshop.entity.enums.ApprovalStatus;
import com.wineshop.entity.enums.ReturnCondition;
import com.wineshop.entity.enums.ReturnRequestType;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public class ReturnRequestResponse {

    private Long id;
    private Long saleId;
    private String invoiceNumber;
    private Long saleItemId;
    private String itemLabel;
    private BigDecimal refundAmount;
    private ReturnRequestType requestType;
    private ReturnCondition conditionType;
    private String reason;
    private ApprovalStatus status;
    private String requestedByName;
    private String reviewedByName;
    private String reviewNote;
    private LocalDateTime createdAt;
    private LocalDateTime reviewedAt;

    public static ReturnRequestResponse fromEntity(ReturnRequest r) {
        ReturnRequestResponse dto = new ReturnRequestResponse();
        dto.id = r.getId();
        dto.saleId = r.getSale().getId();
        dto.invoiceNumber = r.getSale().getInvoiceNumber();
        dto.saleItemId = r.getSaleItem() != null ? r.getSaleItem().getId() : null;
        if (r.getSaleItem() != null) {
            String prod = r.getSaleItem().getProduct().getBrand().getName() + " "
                    + r.getSaleItem().getProduct().getName()
                    + " (" + r.getSaleItem().getProduct().getVolumeMl() + "ml)";
            if (r.getSaleItem().getQuantity() != null && r.getSaleItem().getQuantity() > 1) {
                prod += " × " + r.getSaleItem().getQuantity();
            }
            dto.itemLabel = prod;
            dto.refundAmount = r.getSaleItem().getLineMrp();
        } else {
            dto.itemLabel = "Full Bill (" + r.getSale().getTotalBottles() + " bottles)";
            dto.refundAmount = r.getSale().getTotalMrpAmount()
                    .subtract(r.getSale().getRefundedAmount() == null ? BigDecimal.ZERO : r.getSale().getRefundedAmount())
                    .max(BigDecimal.ZERO);
        }
        dto.requestType = r.getRequestType();
        dto.conditionType = r.getConditionType();
        dto.reason = r.getReason();
        dto.status = r.getStatus();
        dto.requestedByName = r.getRequestedBy().getFullName();
        dto.reviewedByName = r.getReviewedBy() != null ? r.getReviewedBy().getFullName() : null;
        dto.reviewNote = r.getReviewNote();
        dto.createdAt = r.getCreatedAt();
        dto.reviewedAt = r.getReviewedAt();
        return dto;
    }

    public Long getId() { return id; }
    public Long getSaleId() { return saleId; }
    public String getInvoiceNumber() { return invoiceNumber; }
    public Long getSaleItemId() { return saleItemId; }
    public String getItemLabel() { return itemLabel; }
    public BigDecimal getRefundAmount() { return refundAmount; }
    public ReturnRequestType getRequestType() { return requestType; }
    public ReturnCondition getConditionType() { return conditionType; }
    public String getReason() { return reason; }
    public ApprovalStatus getStatus() { return status; }
    public String getRequestedByName() { return requestedByName; }
    public String getReviewedByName() { return reviewedByName; }
    public String getReviewNote() { return reviewNote; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getReviewedAt() { return reviewedAt; }
}
