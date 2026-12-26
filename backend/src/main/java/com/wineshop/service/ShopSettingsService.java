package com.wineshop.service;

import com.wineshop.dto.request.ShopSettingsRequest;
import com.wineshop.dto.response.ShopSettingsResponse;
import com.wineshop.entity.ShopSettings;
import com.wineshop.repository.ShopSettingsRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ShopSettingsService {

    private final ShopSettingsRepository shopSettingsRepository;

    public ShopSettingsService(ShopSettingsRepository shopSettingsRepository) {
        this.shopSettingsRepository = shopSettingsRepository;
    }

    @Transactional(readOnly = true)
    public ShopSettings getSettingsEntity() {
        return shopSettingsRepository.findById(1).orElseGet(() -> {
            ShopSettings s = new ShopSettings();
            s.setId(1);
            s.setShopName("Heritage Wine Shop");
            s.setAddress("Main Market Road, India");
            s.setTaxRatePercent(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            s.setInvoicePrefix("INV");
            s.setDefaultLowStockThreshold(5);
            return s;
        });
    }

    @Transactional(readOnly = true)
    public ShopSettingsResponse getSettings() {
        return ShopSettingsResponse.fromEntity(getSettingsEntity());
    }

    @Transactional
    public ShopSettingsResponse updateSettings(ShopSettingsRequest request) {
        ShopSettings s = shopSettingsRepository.findById(1).orElseGet(() -> {
            ShopSettings created = new ShopSettings();
            created.setId(1);
            return created;
        });
        s.setShopName(request.getShopName().trim());
        s.setAddress(request.getAddress().trim());
        s.setPhone(trimToNull(request.getPhone()));
        s.setExciseLicenseNo(trimToNull(request.getExciseLicenseNo()));
        s.setTaxId(trimToNull(request.getTaxId()));
        s.setTaxRatePercent(request.getTaxRatePercent().setScale(2, RoundingMode.HALF_UP));
        s.setInvoicePrefix(request.getInvoicePrefix().trim().toUpperCase());
        s.setDefaultLowStockThreshold(request.getDefaultLowStockThreshold());
        return ShopSettingsResponse.fromEntity(shopSettingsRepository.save(s));
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
