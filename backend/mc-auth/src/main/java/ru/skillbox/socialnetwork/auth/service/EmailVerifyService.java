package ru.skillbox.socialnetwork.auth.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.skillbox.socialnetwork.auth.entity.EmailVerificationToken;
import ru.skillbox.socialnetwork.auth.entity.User;
import ru.skillbox.socialnetwork.auth.exception.BadRequest;
import ru.skillbox.socialnetwork.auth.exception.Conflict;
import ru.skillbox.socialnetwork.auth.exception.Gone;
import ru.skillbox.socialnetwork.auth.repository.EmailVerificationTokenRepository;
import ru.skillbox.socialnetwork.common.kafka.enums.CodeError;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailVerifyService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final Duration TOKEN_TTL = Duration.ofHours(24);
    private final EmailVerificationTokenRepository tokenRepository;

    @Transactional
    public String createToken(User user) {
        byte[] randomBytes = new byte[32];
        SECURE_RANDOM.nextBytes(randomBytes);

        String rawToken = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);

        String tokenHash = hashToken(rawToken);

        EmailVerificationToken token = tokenRepository.findByUser(user)
                .orElseGet(EmailVerificationToken::new);
        token.setUser(user);
        token.setTokenHash(tokenHash);
        token.setExpiresAt(Instant.now().plus(TOKEN_TTL));
        token.setUsedAt(null);

        tokenRepository.save(token);

        return rawToken;
    }

    @Transactional
    public void verifyToken(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new BadRequest(CodeError.EMAIL_VERIFICATION_TOKEN_INVALID);
        }

        String tokenHash = hashToken(rawToken);

        EmailVerificationToken token = tokenRepository
                .findByTokenHashWithLock(tokenHash)
                .orElseThrow(() ->
                        new BadRequest(CodeError.EMAIL_VERIFICATION_TOKEN_INVALID)
                );

        Instant now = Instant.now();

        if (token.getUsedAt() != null) {
            throw new Conflict(CodeError.EMAIL_VERIFICATION_TOKEN_ALREADY_USED);
        }

        if (!token.getExpiresAt().isAfter(now)) {
            throw new Gone(CodeError.EMAIL_VERIFICATION_TOKEN_EXPIRED);
        }

        User user = token.getUser();
        user.setEmailVerified(true);

        token.setUsedAt(now);
    }

    private String hashToken(String token) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }
}
