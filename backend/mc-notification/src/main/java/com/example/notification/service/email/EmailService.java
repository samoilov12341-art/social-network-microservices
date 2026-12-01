package com.example.notification.service.email;

public interface EmailService {

    void sendPasswordRecoveryEmail(String email, String link);

    void sendPasswordChangeConfirmationEmail(String email, String link);

    void sendPasswordChangedEmail(String email);

    void sendEmailChangeConfirmationEmail(String email, String link);

    void sendEmailChangedEmail(String email);

    void sendEmailRecoveryEmail(String email, String link);

    void sendWelcomeEmail(String email, String firstName);

    void sendAccountBlockedEmail(String email, String reason);

    void sendAccountDeletedEmail(String email);

    void sendEmailVerificationConfirmationEmail(String email, String link);
}
