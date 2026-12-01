package ru.skillbox.socialnetwork.auth.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class AppLinkBuilder {

    @Value("${app.frontend-url}")
    private String frontendUrl;

    public String createPasswordRecoveryLink(String recoveryToken) {
        return String.format("%s/shift-password?temp=%s",
                frontendUrl, recoveryToken);
    }

    public String createChangeEmailLink(String recoveryToken) {
        return String.format("%s/shift-email?temp=%s",
                frontendUrl, recoveryToken);
    }

    public String createEmailVerificationLink(String token) {
        return String.format("%s/verify-email?token=%s",
                frontendUrl, token);
    }
}


