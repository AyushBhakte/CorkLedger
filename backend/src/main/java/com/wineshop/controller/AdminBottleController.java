package com.wineshop.controller;

import com.wineshop.dto.request.BulkRegisterBottleRequest;
import com.wineshop.dto.request.GenerateBottlesRequest;
import com.wineshop.dto.request.RegisterBottleRequest;
import com.wineshop.dto.response.BottleResponse;
import com.wineshop.dto.response.QrCheckResponse;
import com.wineshop.entity.enums.BottleStatus;
import com.wineshop.entity.enums.QrSource;
import com.wineshop.security.SecurityUtils;
import com.wineshop.service.BottleService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/bottles")
public class AdminBottleController {

    private final BottleService bottleService;

    public AdminBottleController(BottleService bottleService) {
        this.bottleService = bottleService;
    }

    @GetMapping
    public List<BottleResponse> list(
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) Long brandId,
            @RequestParam(required = false) BottleStatus status,
            @RequestParam(required = false) QrSource qrSource,
            @RequestParam(required = false) String search) {
        return bottleService.listBottles(productId, brandId, status, qrSource, search);
    }

    @GetMapping("/check-qr")
    public QrCheckResponse checkQr(@RequestParam String qr) {
        return bottleService.checkQr(qr);
    }

    @PostMapping
    public ResponseEntity<BottleResponse> registerSingle(@Valid @RequestBody RegisterBottleRequest request) {
        Long adminId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.status(HttpStatus.CREATED).body(bottleService.registerSingleBottle(request, adminId));
    }

    @PostMapping("/bulk")
    public ResponseEntity<List<BottleResponse>> registerBulk(@Valid @RequestBody BulkRegisterBottleRequest request) {
        Long adminId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.status(HttpStatus.CREATED).body(bottleService.registerBulkBottles(request, adminId));
    }

    @PostMapping("/generate")
    public ResponseEntity<List<BottleResponse>> generateShopQrs(@Valid @RequestBody GenerateBottlesRequest request) {
        Long adminId = SecurityUtils.getCurrentUser().getId();
        return ResponseEntity.status(HttpStatus.CREATED).body(bottleService.generateShopQrBottles(request, adminId));
    }

    @GetMapping("/{id}/qr-image")
    public ResponseEntity<byte[]> qrImage(
            @PathVariable Long id, @RequestParam(defaultValue = "260") int size) {
        byte[] png = bottleService.getQrStickerPng(id, size);
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=bottle-" + id + "-qr.png")
                .body(png);
    }

    @PatchMapping("/{id}/damaged")
    public BottleResponse markDamaged(
            @PathVariable Long id, @RequestBody(required = false) Map<String, String> payload) {
        Long adminId = SecurityUtils.getCurrentUser().getId();
        String note = payload != null ? payload.get("note") : null;
        return bottleService.markBottleDamaged(id, note, adminId);
    }
}
