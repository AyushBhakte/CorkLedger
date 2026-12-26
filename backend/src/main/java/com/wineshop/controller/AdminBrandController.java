package com.wineshop.controller;

import com.wineshop.dto.request.BrandRequest;
import com.wineshop.dto.request.StatusUpdateRequest;
import com.wineshop.dto.response.BrandResponse;
import com.wineshop.entity.enums.AccountStatus;
import com.wineshop.service.BrandService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/brands")
public class AdminBrandController {

    private final BrandService brandService;

    public AdminBrandController(BrandService brandService) {
        this.brandService = brandService;
    }

    @GetMapping
    public List<BrandResponse> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) AccountStatus status) {
        return brandService.listBrands(search, status);
    }

    @PostMapping
    public ResponseEntity<BrandResponse> create(@Valid @RequestBody BrandRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(brandService.createBrand(request));
    }

    @PutMapping("/{id}")
    public BrandResponse update(@PathVariable Long id, @Valid @RequestBody BrandRequest request) {
        return brandService.updateBrand(id, request);
    }

    @PatchMapping("/{id}/status")
    public BrandResponse updateStatus(
            @PathVariable Long id, @Valid @RequestBody StatusUpdateRequest request) {
        return brandService.updateStatus(id, request.getStatus());
    }
}
