package com.wineshop.controller;

import com.wineshop.dto.request.AdminRecoveryResetRequest;
import com.wineshop.dto.request.LoginRequest;
import com.wineshop.dto.response.AuthResponse;
import com.wineshop.security.CustomUserPrincipal;
import com.wineshop.security.RateLimiter;
import jakarta.servlet.http.HttpServletRequest;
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

    private static final int ATTEMPTS_PER_ACCOUNT = 5;
    private static final int ATTEMPTS_PER_ADDRESS = 30;

    private final AuthService authService;
    private final RateLimiter rateLimiter;

    public AuthController(AuthService authService, RateLimiter rateLimiter) {
        this.authService = authService;
        this.rateLimiter = rateLimiter;
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest http) {
        String addressKey = "login-ip:" + http.getRemoteAddr();
        String accountKey = "login:" + http.getRemoteAddr() + ":" + request.getEmail().trim().toLowerCase();
        rateLimiter.hit(addressKey, ATTEMPTS_PER_ADDRESS);
        rateLimiter.hit(accountKey, ATTEMPTS_PER_ACCOUNT);
        AuthResponse response = authService.login(request);
        rateLimiter.reset(accountKey);
        rateLimiter.refund(addressKey);
        return response;
    }

    @PostMapping("/reset-admin-password")
    public Map<String, String> resetAdminPassword(
            @Valid @RequestBody AdminRecoveryResetRequest request, HttpServletRequest http) {
        String key = "recovery:" + http.getRemoteAddr();
        rateLimiter.hit(key, ATTEMPTS_PER_ACCOUNT);
        authService.resetAdminPassword(request);
        rateLimiter.reset(key);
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
