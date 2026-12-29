package com.wineshop.controller;

import com.wineshop.dto.request.ReturnReviewDto;
import com.wineshop.dto.response.ReturnRequestResponse;
import com.wineshop.dto.response.SaleResponse;
import com.wineshop.entity.enums.ApprovalStatus;
import com.wineshop.entity.enums.ReturnCondition;
import com.wineshop.security.SecurityUtils;
import com.wineshop.service.ReturnRequestService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
public class AdminReturnController {

    private final ReturnRequestService returnRequestService;

    public AdminReturnController(ReturnRequestService returnRequestService) {
        this.returnRequestService = returnRequestService;
    }

    @GetMapping("/returns")
    public List<ReturnRequestResponse> listReturns(@RequestParam(required = false) ApprovalStatus status) {
        return returnRequestService.listForAdmin(status);
    }

    @PostMapping("/returns/{id}/approve")
    public ReturnRequestResponse approve(
            @PathVariable Long id, @Valid @RequestBody(required = false) ReturnReviewDto body) {
        Long adminId = SecurityUtils.getCurrentUser().getId();
        return returnRequestService.approveRequest(id, body, adminId);
    }

    @PostMapping("/returns/{id}/reject")
    public ReturnRequestResponse reject(
            @PathVariable Long id, @Valid @RequestBody(required = false) ReturnReviewDto body) {
        Long adminId = SecurityUtils.getCurrentUser().getId();
        return returnRequestService.rejectRequest(id, body, adminId);
    }

    @PostMapping("/sales/{id}/cancel")
    public SaleResponse cancelSale(
            @PathVariable Long id, @Valid @RequestBody(required = false) ReturnReviewDto body) {
        Long adminId = SecurityUtils.getCurrentUser().getId();
        ReturnCondition cond = body != null ? body.getConditionType() : ReturnCondition.RESELLABLE;
        String note = body != null ? body.getNote() : null;
        return returnRequestService.cancelBillByAdmin(id, cond, note, adminId);
    }

    @PostMapping("/sales/{id}/items/{itemId}/return")
    public SaleResponse returnItem(
            @PathVariable Long id,
            @PathVariable Long itemId,
            @Valid @RequestBody(required = false) ReturnReviewDto body) {
        Long adminId = SecurityUtils.getCurrentUser().getId();
        ReturnCondition cond = body != null ? body.getConditionType() : ReturnCondition.RESELLABLE;
        String note = body != null ? body.getNote() : null;
        return returnRequestService.returnItemByAdmin(id, itemId, cond, note, adminId);
    }
}
