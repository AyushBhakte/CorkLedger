package com.wineshop.controller;

import com.wineshop.dto.request.CreateSellerRequest;
import com.wineshop.dto.request.ResetPasswordRequest;
import com.wineshop.dto.request.StatusUpdateRequest;
import com.wineshop.dto.request.UpdateSellerRequest;
import com.wineshop.dto.response.SellerResponse;
import com.wineshop.service.SellerManagementService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/sellers")
public class AdminSellerController {

    private final SellerManagementService sellerService;

    public AdminSellerController(SellerManagementService sellerService) {
        this.sellerService = sellerService;
    }

    @GetMapping
    public List<SellerResponse> allSellers() {
        return sellerService.listSellers();
    }

    @PostMapping
    public ResponseEntity<SellerResponse> addSeller(@Valid @RequestBody CreateSellerRequest body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(sellerService.createSeller(body));
    }

    @PutMapping("/{id}")
    public SellerResponse editSeller(@PathVariable Long id, @Valid @RequestBody UpdateSellerRequest body) {
        return sellerService.updateSeller(id, body);
    }

    @PatchMapping("/{id}/status")
    public SellerResponse toggleStatus(@PathVariable Long id, @Valid @RequestBody StatusUpdateRequest body) {
        return sellerService.updateStatus(id, body.getStatus());
    }

    @PatchMapping("/{id}/reset-password")
    public Map<String, String> resetPwd(@PathVariable Long id, @Valid @RequestBody ResetPasswordRequest body) {
        sellerService.resetPassword(id, body.getNewPassword());
        return Map.of("message", "Seller password updated.");
    }

    @GetMapping("/{id}/performance")
    public SellerResponse performance(@PathVariable Long id) {
        return sellerService.getSellerPerformance(id);
    }
}
