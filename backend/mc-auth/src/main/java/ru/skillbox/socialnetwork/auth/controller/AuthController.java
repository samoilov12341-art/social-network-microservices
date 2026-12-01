package ru.skillbox.socialnetwork.auth.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ru.skillbox.socialnetwork.auth.service.AuthService;
import ru.skillbox.socialnetwork.common.dto.*;
import ru.skillbox.socialnetwork.dto.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Slf4j
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public ResponseEntity<String> register(@Valid @RequestBody RegistrationDto registrationDto) {
        authService.register(registrationDto);
        return ResponseEntity.ok("Registration successful");
    }

    @PostMapping("/login")
    public ResponseEntity<TokenResponse> login(@RequestBody AuthenticateRq authenticateRq) {
        return ResponseEntity.ok(authService.login(authenticateRq));
    }

    @PostMapping("/logout")
    public ResponseEntity<String> logoutUser() {
        authService.logout();
        return ResponseEntity.ok("Logged out successfully");
    }

    @PostMapping("/refresh")
    public ResponseEntity<TokenResponse> refreshToken(
            @RequestBody RefreshTokenRq request) {
        return ResponseEntity.ok(authService.refresh(request.refreshToken()));
    }

    @GetMapping("/validate")
    public ResponseEntity<Boolean> validateToken(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.ok(false);
        }
        String token = authHeader.substring(7);
        boolean result = authService.validate(token);

        return ResponseEntity.ok(result);
    }

    @GetMapping("/captcha")
    public ResponseEntity<CaptchaDto> generateCaptcha() {
        return ResponseEntity.ok(authService.generateCaptcha());
    }

    @PostMapping("/password/recovery")
    public ResponseEntity<String> recoverPassword(
            @RequestBody RecoveryPasswordLinkRq recoveryPasswordLinkRq) {
        authService.sendChangePasswordLink(recoveryPasswordLinkRq);
        return ResponseEntity.ok("If the account exists, a recovery email has been sent");
    }

    @PostMapping("/change-password-link")
    public ResponseEntity<String> requestChangePassword(
            @RequestBody PasswordChangeDto dto) {
        authService.resetPassword(dto);
        return ResponseEntity.ok("If the account exists, a recovery email has been sent");
    }

    @PostMapping("/change-email-link")
    public ResponseEntity<String> requestChangeEmail(
            @RequestBody RecoveryEmailRq request) {
        authService.sendChangeEmailLink(request.email());
        return ResponseEntity.ok("If the account exists, a recovery email has been sent");
    }

    @PutMapping("/password")
    public ResponseEntity<String> changePassword(@RequestBody PasswordShiftDto request) {
        authService.changePassword(request);
        return ResponseEntity.ok("Password has been changed successfully");
    }

    @PutMapping("/email")
    public ResponseEntity<String> changeEmail(@RequestBody EmailShiftDto request) {
        authService.changeEmail(request);
        return ResponseEntity.ok("Email updated successfully");
    }

    @PostMapping("/email/verify")
    public ResponseEntity<Void> verifyEmail(@Valid @RequestBody EmailVerificationRequest request) {
        authService.verifyEmail(request.getToken());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/email/verify/resend")
    public ResponseEntity<Void> resendVerificationEmail(@Valid @RequestBody ResendEmailVerificationRequest request) {
        authService.resendVerificationEmail(request.getEmail());
        return ResponseEntity.accepted().build();
    }
}
