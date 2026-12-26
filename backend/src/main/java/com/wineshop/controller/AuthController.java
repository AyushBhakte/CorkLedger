package com.wineshop.controller;

import com.wineshop.dto.request.AdminRecoveryResetRequest;
import com.wineshop.dto.request.LoginRequest;
import com.wineshop.dto.response.AuthResponse;
import com.wineshop.security.CustomUserPrincipal;
import com.wineshop.security.SecurityUtils;
import com.wineshop.service.AuthService;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/reset-admin-password")
    public Map<String, String> resetAdminPassword(@Valid @RequestBody AdminRecoveryResetRequest request) {
        authService.resetAdminPassword(request);
        return Map.of("message", "Admin password has been reset. You can sign in with your new password now.");
    }

    @GetMapping("/me")
    public Map<String, Object> me() {
        CustomUserPrincipal user = SecurityUtils.getCurrentUser();
        return Map.of(
                "userId", user.getId(),
                "fullName", user.getFullName(),
                "email", user.getEmail(),
                "role", user.getRole().name()
        );
    }
}
