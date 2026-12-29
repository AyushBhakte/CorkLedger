package com.wineshop.controller;

import com.wineshop.dto.request.CheckoutRequest;
import com.wineshop.dto.request.ReturnRequestCreateDto;
import com.wineshop.dto.response.BottleResponse;
import com.wineshop.dto.response.BrandInventoryResponse;
import com.wineshop.dto.response.ProductResponse;
import com.wineshop.dto.response.ReturnRequestResponse;
import com.wineshop.dto.response.SaleLookupResponse;
import com.wineshop.dto.response.SaleResponse;
import com.wineshop.dto.response.SellerDashboardResponse;
import com.wineshop.dto.response.ShopSettingsResponse;
import com.wineshop.security.SecurityUtils;
import com.wineshop.service.InventoryService;
import com.wineshop.service.ReportService;
import com.wineshop.service.ReturnRequestService;
import com.wineshop.service.SaleService;
import com.wineshop.service.ShopSettingsService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/seller")
public class SellerController {

    private final ReportService reportService;
    private final InventoryService inventoryService;
    private final SaleService saleService;
    private final ReturnRequestService returnRequestService;
    private final ShopSettingsService shopSettingsService;

    public SellerController(
            ReportService reportService,
            InventoryService inventoryService,
            SaleService saleService,
            ReturnRequestService returnRequestService,
            ShopSettingsService shopSettingsService) {
        this.reportService = reportService;
        this.inventoryService = inventoryService;
        this.saleService = saleService;
        this.returnRequestService = returnRequestService;
        this.shopSettingsService = shopSettingsService;
    }

    @GetMapping("/dashboard")
    public SellerDashboardResponse dashboard() {
        Long sellerId = SecurityUtils.getCurrentUser().getId();
        return reportService.getSellerDashboard(sellerId);
    }

    @GetMapping("/settings")
    public ShopSettingsResponse shopInfo() {
        return shopSettingsService.getSettings();
    }

    @GetMapping("/inventory/by-brand")
    public List<BrandInventoryResponse> inventoryByBrand() {
        return inventoryService.getInventoryByBrand();
    }

    @GetMapping("/inventory/by-product")
    public List<ProductResponse> inventoryByProduct(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long brandId) {
        // Sellers view read-only inventory WITHOUT wholesale purchase price
        return inventoryService.getInventoryByProduct(search, brandId, false);
    }

    @GetMapping("/bottles/lookup")
    public BottleResponse lookupBottle(@RequestParam String qr) {
        return saleService.lookupBottleForSale(qr);
    }

    @GetMapping("/lookup")
    public SaleLookupResponse lookupCode(@RequestParam String code) {
        return saleService.lookupCodeForSale(code);
    }

    @GetMapping("/returns")
    public List<ReturnRequestResponse> myReturns() {
        Long sellerId = SecurityUtils.getCurrentUser().getId();
        return returnRequestService.listForSeller(sellerId);
    }

    @PostMapping("/returns")
    public ResponseEntity<ReturnRequestResponse> submitReturn(@Valid @RequestBody ReturnRequestCreateDto request) {
        Long sellerId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(returnRequestService.createSellerRequest(request, sellerId));
    }

    @PostMapping("/sales")
    public ResponseEntity<SaleResponse> checkout(@Valid @RequestBody CheckoutRequest request) {
        Long sellerId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.status(HttpStatus.CREATED).body(saleService.checkout(request, sellerId));
    }

    @GetMapping("/sales")
    public List<SaleResponse> mySales(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        Long sellerId = SecurityUtils.getCurrentUser().getId();
        return saleService.listSales(sellerId, from, to);
    }

    @GetMapping("/sales/{id}")
    public SaleResponse mySaleDetail(@PathVariable Long id) {
        var user = SecurityUtils.getCurrentUser();
        if (user.getRole() == com.wineshop.entity.enums.Role.ADMIN) {
            return saleService.getSaleForAdmin(id);
        }
        return saleService.getSaleForSeller(id, user.getId());
    }

    @GetMapping("/sales/{id}/receipt")
    public ResponseEntity<byte[]> mySaleReceipt(
            @PathVariable Long id, @RequestParam(defaultValue = "a5") String format) {
        var user = SecurityUtils.getCurrentUser();
        byte[] pdf = (user.getRole() == com.wineshop.entity.enums.Role.ADMIN)
                ? saleService.generateReceiptPdfForAdmin(id, format)
                : saleService.generateReceiptPdfForSeller(id, user.getId(), format);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=invoice-" + id + "-" + format + ".pdf")
                .body(pdf);
    }
}
