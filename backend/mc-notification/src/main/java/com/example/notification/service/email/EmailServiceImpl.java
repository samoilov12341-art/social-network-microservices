package com.example.notification.service.email;

import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.from}")
    private String from;

    @Override
    public void sendWelcomeEmail(String email, String firstName) {
        sendEmail(email, "Welcome to Social Network", "Hello, %s! Your account has been successfully registered. Welcome to our platform! ".formatted(firstName));
    }

    @Override
    public void sendAccountBlockedEmail(String email, String reason) {
        sendEmail(email, "Account blocked", "Your account has been blocked. Reason: %s".formatted(reason));
    }

    @Override
    public void sendAccountDeletedEmail(String email) {
        sendEmail(email, "Account deleted", "Your account has been deleted successfully.");
    }

    @Override
    public void sendPasswordRecoveryEmail(String email, String link) {
        sendEmail(email, "Password recovery", " To recover your password use the link: %s".formatted(link));
    }

    @Override
    public void sendPasswordChangeConfirmationEmail(String email, String link) {
        sendEmail(email, "Confirm password change", "To confirm password change use the link: %s".formatted(link));
    }

    @Override
    public void sendPasswordChangedEmail(String email) {
        sendEmail(email, "Password changed", "Your password has been changed successfully. If it was not you, contact support immediately");
    }

    @Override
    public void sendEmailChangeConfirmationEmail(String email, String link) {
        sendEmail(email, "Confirm email change", "To confirm email change use the link: %s".formatted(link));
    }

    @Override
    public void sendEmailChangedEmail(String email) {
        sendEmail(email, "Email changed", "Your email has been changed successfully. If it was not you, contact support immediately");
    }

    @Override
    public void sendEmailRecoveryEmail(String email, String link) {
        sendEmail(email, "Email recovery", "To recover your email use the link: %s".formatted(link));
    }

    @Override
    public void sendEmailVerificationConfirmationEmail(String email, String link) {
        sendEmail(email, "Confirm your email address", "To verify your email address, follow this link: %s".formatted(link));
    }

    private void sendEmail(String to, String subject, String text) {
        if (!isValidEmail(to)) {
            log.warn("Invalid email address: {}", to);
            return;
        }

        SimpleMailMessage message = new SimpleMailMessage();

        message.setFrom(from);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(text);

        log.info("Sending email to {}", to);
        mailSender.send(message);
        log.info("Email sent to {}", to);
    }

    private boolean isValidEmail(String email) {
        try {
            InternetAddress address = new InternetAddress(email);
            address.validate();
            return true;
        } catch (AddressException e) {
            return false;
        }
    }

}
