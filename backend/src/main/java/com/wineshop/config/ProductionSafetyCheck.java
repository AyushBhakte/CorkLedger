package com.wineshop.config;

import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Refuses to start the "prod" profile with development or placeholder settings. */
@Component
@Profile("prod")
public class ProductionSafetyCheck {

    public ProductionSafetyCheck(
            @Value("${app.jwt.secret:}") String jwtSecret,
            @Value("${app.recovery.admin-code:}") String recoveryCode,
            @Value("${app.cors.allowed-origins:}") String corsOrigins,
            @Value("${spring.datasource.password:}") String dbPassword,
            @Value("${app.seed.admin-password:}") String seedPassword) {
        List<String> problems = new ArrayList<>();
        if (jwtSecret.startsWith("change-this") || jwtSecret.startsWith("test-")) {
            problems.add("JWT_SECRET is still a placeholder.");
        }
        if (!recoveryCode.isBlank()
                && (recoveryCode.startsWith("replace-with") || recoveryCode.trim().length() < 16)) {
            problems.add("ADMIN_RECOVERY_CODE must be empty or a private value of 16+ characters.");
        }
        if (corsOrigins.isBlank() || corsOrigins.contains("*") || corsOrigins.contains("localhost")
                || corsOrigins.contains("127.0.0.1") || corsOrigins.contains("http://")) {
            problems.add("CORS_ALLOWED_ORIGINS must list only your https:// site address.");
        }
        if (dbPassword.isBlank()) {
            problems.add("DB_PASSWORD must not be empty.");
        }
        if ("ChangeMe@123".equals(seedPassword)) {
            problems.add("SEED_ADMIN_PASSWORD is still the example password.");
        }
        if (!problems.isEmpty()) {
            throw new IllegalStateException("Unsafe production configuration: " + String.join(" ", problems));
        }
    }
}
