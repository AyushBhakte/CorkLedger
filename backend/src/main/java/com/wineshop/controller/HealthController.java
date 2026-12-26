package com.wineshop.controller;

import com.wineshop.entity.ShopSettings;
import com.wineshop.service.ShopSettingsService;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {

    private final ShopSettingsService shopSettingsService;

    public HealthController(ShopSettingsService shopSettingsService) {
        this.shopSettingsService = shopSettingsService;
    }

    @GetMapping("/api/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "service", "wine-shop-backend");
    }

    @GetMapping("/api/public/shop-info")
    public Map<String, String> publicShopInfo() {
        ShopSettings s = shopSettingsService.getSettingsEntity();
        return Map.of(
                "shopName", s.getShopName() != null ? s.getShopName() : "Wine Shop",
                "address", s.getAddress() != null ? s.getAddress() : ""
        );
    }
}
