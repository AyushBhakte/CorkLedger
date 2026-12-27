package com.wineshop.security;

import com.wineshop.exception.BadRequestException;
import java.nio.charset.StandardCharsets;

public final class PasswordPolicy {

    private PasswordPolicy() {
    }

    /** BCrypt only reads the first 72 bytes, and Spring Security rejects longer input. */
    public static void requireEncodable(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BadRequestException("Password is too long. Use at most 72 characters.");
        }
    }
}
