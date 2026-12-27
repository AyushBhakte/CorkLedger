package com.wineshop.controller;

import com.wineshop.entity.ShopSettings;
import com.wineshop.service.ShopSettingsService;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Map;
import javax.sql.DataSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {

    private final ShopSettingsService shopSettingsService;

    private final DataSource dataSource;

    public HealthController(ShopSettingsService shopSettingsService, DataSource dataSource) {
        this.shopSettingsService = shopSettingsService;
        this.dataSource = dataSource;
    }

    @GetMapping("/api/health")
    public ResponseEntity<Map<String, String>> health() {
        boolean databaseUp;
        try (Connection connection = dataSource.getConnection()) {
            databaseUp = connection.isValid(2);
        } catch (SQLException ex) {
            databaseUp = false;
        }
        String status = databaseUp ? "UP" : "DOWN";
        return ResponseEntity.status(databaseUp ? HttpStatus.OK : HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of("status", status, "database", status, "service", "wine-shop-backend"));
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
