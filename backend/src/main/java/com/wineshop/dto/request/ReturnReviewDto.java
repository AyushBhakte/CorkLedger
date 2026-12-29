package com.wineshop.dto.request;

import com.wineshop.entity.enums.ReturnCondition;
import jakarta.validation.constraints.Size;

public class ReturnReviewDto {

    @Size(max = 255)
    private String note;

    private ReturnCondition conditionType;

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public ReturnCondition getConditionType() { return conditionType; }
    public void setConditionType(ReturnCondition conditionType) { this.conditionType = conditionType; }
}
