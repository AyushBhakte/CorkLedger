package com.wineshop.controller;

import com.wineshop.dto.response.BrandInventoryResponse;
import com.wineshop.dto.response.ProductResponse;
import com.wineshop.dto.response.StockMovementResponse;
import com.wineshop.entity.enums.MovementType;
import com.wineshop.service.InventoryService;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/inventory")
public class AdminInventoryController {

    private final InventoryService inventoryService;

    public AdminInventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping("/summary")
    public Map<String, Long> summary() {
        return inventoryService.getSummary();
    }

    @GetMapping("/by-brand")
    public List<BrandInventoryResponse> byBrand() {
        return inventoryService.getInventoryByBrand();
    }

    @GetMapping("/by-product")
    public List<ProductResponse> byProduct(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long brandId) {
        return inventoryService.getInventoryByProduct(search, brandId, true);
    }

    @GetMapping("/low-stock")
    public List<ProductResponse> lowStock() {
        return inventoryService.getLowStockProducts();
    }

    @GetMapping("/movements")
    public List<StockMovementResponse> movements(
            @RequestParam(required = false) MovementType type,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String search) {
        return inventoryService.getMovements(type, from, to, search);
    }
}
