package com.wineshop.controller;

import com.wineshop.dto.request.PurchaseRequest;
import com.wineshop.dto.request.StatusUpdateRequest;
import com.wineshop.dto.request.SupplierRequest;
import com.wineshop.dto.response.PurchaseResponse;
import com.wineshop.dto.response.SupplierResponse;
import com.wineshop.security.SecurityUtils;
import com.wineshop.service.PurchaseService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
public class AdminPurchaseController {

    private final PurchaseService purchaseService;

    public AdminPurchaseController(PurchaseService purchaseService) {
        this.purchaseService = purchaseService;
    }

    @GetMapping("/suppliers")
    public List<SupplierResponse> suppliers() {
        return purchaseService.listSuppliers();
    }

    @PostMapping("/suppliers")
    public ResponseEntity<SupplierResponse> createSupplier(@Valid @RequestBody SupplierRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(purchaseService.createSupplier(req));
    }

    @PutMapping("/suppliers/{id}")
    public SupplierResponse updateSupplier(@PathVariable Long id, @Valid @RequestBody SupplierRequest req) {
        return purchaseService.updateSupplier(id, req);
    }

    @PatchMapping("/suppliers/{id}/status")
    public SupplierResponse updateSupplierStatus(
            @PathVariable Long id, @Valid @RequestBody StatusUpdateRequest req) {
        return purchaseService.updateSupplierStatus(id, req.getStatus());
    }

    @GetMapping("/purchases")
    public List<PurchaseResponse> purchases() {
        return purchaseService.listPurchases();
    }

    @PostMapping("/purchases")
    public ResponseEntity<PurchaseResponse> recordPurchase(@Valid @RequestBody PurchaseRequest req) {
        Long adminId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.status(HttpStatus.CREATED).body(purchaseService.recordPurchase(req, adminId));
    }
}
