package com.example.notification.security.util;

import org.springframework.security.core.context.SecurityContextHolder;

import java.util.UUID;

public class SecurityUtils {

    public static UUID getCurrentUserId() {
        var auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth == null || auth.getPrincipal() == null) {
            throw new RuntimeException("User not authenticated");
        }
        Object principal = auth.getPrincipal();

        if (principal instanceof UUID uuid) {
            return uuid;
        }

        throw new RuntimeException("Invalid authentication principal");
    }
}
