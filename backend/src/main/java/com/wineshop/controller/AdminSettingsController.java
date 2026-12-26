package com.wineshop.controller;

import com.wineshop.dto.request.ShopSettingsRequest;
import com.wineshop.dto.response.ShopSettingsResponse;
import com.wineshop.service.ShopSettingsService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/settings")
public class AdminSettingsController {

    private final ShopSettingsService shopSettingsService;

    public AdminSettingsController(ShopSettingsService shopSettingsService) {
        this.shopSettingsService = shopSettingsService;
    }

    @GetMapping
    public ShopSettingsResponse getSettings() {
        return shopSettingsService.getSettings();
    }

    @PutMapping
    public ShopSettingsResponse updateSettings(@Valid @RequestBody ShopSettingsRequest request) {
        return shopSettingsService.updateSettings(request);
    }
}
