package com.wineshop.config;

import com.wineshop.entity.ShopSettings;
import com.wineshop.entity.User;
import com.wineshop.entity.enums.AccountStatus;
import com.wineshop.entity.enums.Role;
import com.wineshop.repository.ShopSettingsRepository;
import com.wineshop.repository.UserRepository;
import java.math.BigDecimal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final ShopSettingsRepository shopSettingsRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    private final boolean seedEnabled;
    private final String adminName;
    private final String adminEmail;
    private final String adminPassword;
    private final String shopName;
    private final String shopAddress;

    public DataSeeder(
            ShopSettingsRepository shopSettingsRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.seed.enabled:true}") boolean seedEnabled,
            @Value("${app.seed.admin-name:Shop Owner}") String adminName,
            @Value("${app.seed.admin-email:admin@wineshop.local}") String adminEmail,
            @Value("${app.seed.admin-password:}") String adminPassword,
            @Value("${app.seed.shop-name:Heritage Wine Shop}") String shopName,
            @Value("${app.seed.shop-address:Main Market Road, India}") String shopAddress) {
        this.shopSettingsRepository = shopSettingsRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.seedEnabled = seedEnabled;
        this.adminName = adminName;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
        this.shopName = shopName;
        this.shopAddress = shopAddress;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!seedEnabled) {
            return;
        }

        if (!shopSettingsRepository.existsById(1)) {
            ShopSettings settings = new ShopSettings();
            settings.setId(1);
            settings.setShopName(shopName);
            settings.setAddress(shopAddress);
            settings.setTaxRatePercent(BigDecimal.ZERO.setScale(2));
            settings.setInvoicePrefix("INV");
            settings.setDefaultLowStockThreshold(5);
            shopSettingsRepository.save(settings);
            log.info("Initialized default shop_settings row (id=1).");
        }

        if (!userRepository.existsByRole(Role.ADMIN)) {
            if (adminPassword == null || adminPassword.isBlank()) {
                log.warn("No ADMIN account exists and SEED_ADMIN_PASSWORD is empty. Set SEED_ADMIN_PASSWORD to auto-create the initial admin user.");
                return;
            }
            User admin = new User();
            admin.setFullName(adminName.trim());
            admin.setEmail(adminEmail.trim().toLowerCase());
            admin.setPasswordHash(passwordEncoder.encode(adminPassword));
            admin.setRole(Role.ADMIN);
            admin.setStatus(AccountStatus.ACTIVE);
            userRepository.save(admin);
            log.info("Seeded initial ADMIN account: {}", admin.getEmail());
        }
    }
}
