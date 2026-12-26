package com.wineshop.dto.response;

import com.wineshop.entity.enums.Role;

public class AuthResponse {

    private String token;
    private long expiresInMs;
    private Long userId;
    private String fullName;
    private String email;
    private Role role;

    public AuthResponse(String token, long expiresInMs, Long userId, String fullName, String email, Role role) {
        this.token = token;
        this.expiresInMs = expiresInMs;
        this.userId = userId;
        this.fullName = fullName;
        this.email = email;
        this.role = role;
    }

    public String getToken() {
        return token;
    }

    public long getExpiresInMs() {
        return expiresInMs;
    }

    public Long getUserId() {
        return userId;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public Role getRole() {
        return role;
    }
}
