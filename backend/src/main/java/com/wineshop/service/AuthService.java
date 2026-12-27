package com.wineshop.service;

import com.wineshop.dto.request.AdminRecoveryResetRequest;
import com.wineshop.dto.request.LoginRequest;
import com.wineshop.dto.response.AuthResponse;
import com.wineshop.entity.User;
import com.wineshop.entity.enums.AccountStatus;
import com.wineshop.entity.enums.Role;
import com.wineshop.exception.BadRequestException;
import com.wineshop.exception.ForbiddenException;
import com.wineshop.exception.ResourceNotFoundException;
import com.wineshop.repository.UserRepository;
import com.wineshop.security.CustomUserPrincipal;
import com.wineshop.security.JwtUtil;
import com.wineshop.security.PasswordPolicy;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final JwtUtil jwtUtil;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminRecoveryCode;
    private final String dummyHash;

    public AuthService(
            JwtUtil jwtUtil,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.recovery.admin-code:}") String adminRecoveryCode) {
        this.jwtUtil = jwtUtil;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.dummyHash = passwordEncoder.encode("no-such-account");
        this.adminRecoveryCode = adminRecoveryCode != null ? adminRecoveryCode.trim() : "";
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(email).orElse(null);

        // Same message and similar timing whether or not the account exists
        boolean passwordOk = passwordEncoder.matches(
                request.getPassword(), user != null ? user.getPasswordHash() : dummyHash);
        if (user == null || !passwordOk) {
            throw new BadCredentialsException("Incorrect email or password.");
        }

        if (user.getStatus() != AccountStatus.ACTIVE) {
            throw new DisabledException("Your account has been deactivated. Contact the shop owner.");
        }

        CustomUserPrincipal principal = new CustomUserPrincipal(user);
        String token = jwtUtil.generateToken(principal);
        return new AuthResponse(
                token,
                jwtUtil.getExpirationMs(),
                principal.getId(),
                principal.getFullName(),
                principal.getEmail(),
                principal.getRole()
        );
    }

    @Transactional
    public void resetAdminPassword(AdminRecoveryResetRequest request) {
        if (adminRecoveryCode.isEmpty()) {
            throw new BadRequestException(
                    "Admin recovery code is not configured. Set ADMIN_RECOVERY_CODE in application-dev.properties and restart the backend.");
        }
        boolean matches = MessageDigest.isEqual(
                adminRecoveryCode.getBytes(StandardCharsets.UTF_8),
                request.getRecoveryCode().trim().getBytes(StandardCharsets.UTF_8)
        );
        if (!matches) {
            throw new ForbiddenException("Invalid recovery code.");
        }
        String email = request.getEmail().trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ForbiddenException("Recovery is not available for this email."));
        if (user.getRole() != Role.ADMIN) {
            throw new ForbiddenException("Recovery is not available for this email.");
        }
        PasswordPolicy.requireEncodable(request.getNewPassword());
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
    }
}
