package ru.skillbox.socialnetwork.auth.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.skillbox.socialnetwork.auth.entity.User;
import ru.skillbox.socialnetwork.auth.exception.*;
import ru.skillbox.socialnetwork.auth.kafka.producer.AccountProducerService;
import ru.skillbox.socialnetwork.auth.kafka.producer.NotificationProducerService;
import ru.skillbox.socialnetwork.auth.mapper.UserMapper;
import ru.skillbox.socialnetwork.auth.repository.UserRepository;
import ru.skillbox.socialnetwork.auth.security.SecurityUtils;
import ru.skillbox.socialnetwork.common.dto.*;
import ru.skillbox.socialnetwork.common.kafka.enums.CodeError;
import ru.skillbox.socialnetwork.common.kafka.enums.RecoveryEventType;
import ru.skillbox.socialnetwork.dto.RecoveryTokenData;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final TokenStorageService tokenStorage;
    private final AppLinkBuilder linkBuilder;
    private final UserMapper userMapper;
    private final CaptchaService captchaService;
    private final AccountProducerService accountProducer;
    private final NotificationProducerService notificationProducer;
    private final EmailVerifyService emailVerificationTokenService;

    @Transactional
    public void register(RegistrationDto dto) {
        validateRegistration(dto);

        User user = userMapper.toEntity(dto);
        userRepository.save(user);

        sendVerificationEmail(user);

        accountProducer.sendUserRegistered(
                user.getId(),
                user.getEmail(),
                dto.getFirstName(),
                dto.getLastName()
        );
    }

    public TokenResponse login(AuthenticateRq request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new NotFound(CodeError.USER_NOT_FOUND));
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new Unauthorized(CodeError.INVALID_PASSWORD);
        }

        checkUserStatus(user);

        if (!user.isEmailVerified()) {
            throw new Forbidden(CodeError.EMAIL_NOT_VERIFIED);
        }

        return generateTokens(user);
    }

    public void logout() {
        String token = SecurityUtils.getCurrentToken();
        if (token == null) {
            return;
        }
        long ttl = jwtService.getExpirationMillisFromAccessToken(token);
        tokenStorage.blacklistToken(token, ttl);
        tokenStorage.deleteRefreshToken(token);
    }

    public TokenResponse refresh(String refreshToken) {
        if (!jwtService.isRefreshTokenValid(refreshToken)) {
            log.info("Invalid token");
            throw new Unauthorized(CodeError.TOKEN_INVALID);
        }
        String userId = tokenStorage.getUserIdByRefreshToken(refreshToken);
        if (userId == null) {
            throw new Unauthorized(CodeError.TOKEN_INVALID);
        }
        User user = userRepository.findById(UUID.fromString(userId))
                .orElseThrow(() -> new NotFound(CodeError.USER_NOT_FOUND));

        checkUserStatus(user);

        if (!user.isEmailVerified()) {
            throw new Forbidden(CodeError.EMAIL_NOT_VERIFIED);
        }

        tokenStorage.deleteRefreshToken(refreshToken);

        return generateTokens(user);
    }

    public boolean validate(String token) {
        return jwtService.isAccessTokenValid(token);
    }

    public CaptchaDto generateCaptcha() {
        return captchaService.generate();
    }

    public void sendChangePasswordLink(RecoveryPasswordLinkRq request) {
        userRepository.findByEmail(request.getEmail())
                .ifPresent(user -> {
                    String recoveryToken = UUID.randomUUID().toString();
                    tokenStorage.saveRecoveryToken(recoveryToken, user.getId(), request.getEmail());

                    String link = linkBuilder.createPasswordRecoveryLink(recoveryToken);
                    notificationProducer.sendRecoveryOrChangeEvent(
                            user.getEmail(),
                            link,
                            RecoveryEventType.PASSWORD_RECOVERY);
                });
    }

    @Transactional
    public void changePassword(PasswordShiftDto request) {
        captchaService.validateCaptcha(request.getCaptchaSecret(), request.getCaptchaCode());

        RecoveryTokenData tokenData = tokenStorage.getRecoveryToken(request.getTemp());
        if (tokenData == null || tokenData.userId() == null) {
            throw new Unauthorized(CodeError.TOKEN_INVALID);
        }
        String userId = tokenData.userId();

        User user = userRepository.findById(UUID.fromString(userId))
                .orElseThrow(() -> new NotFound(CodeError.USER_NOT_FOUND));
        if (passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BadRequest(CodeError.PASSWORD_MATCHES_OLD);
        }
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        tokenStorage.deleteRecoveryToken(request.getTemp());
    }

    public void sendChangeEmailLink(String email) {
        UUID currentUserId = SecurityUtils.getCurrentUserId();

        userRepository.findById(currentUserId)
                .ifPresent(user -> {
                    String recoveryToken = UUID.randomUUID().toString();
                    tokenStorage.saveRecoveryToken(recoveryToken, user.getId(), user.getEmail());

                    String link = linkBuilder.createChangeEmailLink(recoveryToken);
                    notificationProducer.sendRecoveryOrChangeEvent(
                            email,
                            link,
                            RecoveryEventType.EMAIL_RECOVERY);
                });
    }

    @Transactional
    public void changeEmail(EmailShiftDto request) {
        captchaService.validateCaptcha(request.getCaptchaSecret(), request.getCaptchaCode());
        RecoveryTokenData tokenData = tokenStorage.getRecoveryToken(request.getTemp());
        if (tokenData == null || tokenData.userId() == null) {
            throw new Unauthorized(CodeError.TOKEN_INVALID);
        }
        String userId = tokenData.userId();

        User user = userRepository.findById(UUID.fromString(userId))
                .orElseThrow(() -> new NotFound(CodeError.USER_NOT_FOUND));
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new Conflict(CodeError.USER_ALREADY_EXISTS);
        }
        user.setEmail(request.getEmail());
        user.setEmailVerified(false);

        sendVerificationEmail(user);

        tokenStorage.deleteRecoveryToken(request.getTemp());
        accountProducer.sendUserChanged(
                user.getId(),
                request.getEmail());
    }

    private void validateRegistration(RegistrationDto dto) {
        if (dto.getPassword1() != null && !dto.getPassword1().equals(dto.getPassword2())) {
            throw new BadRequest(CodeError.PASSWORDS_NOT_MATCH);
        }
        if (userRepository.existsByEmail(dto.getEmail())) {
            throw new Conflict(CodeError.USER_ALREADY_EXISTS);
        }
        captchaService.validateCaptcha(dto.getCaptchaSecret(), dto.getCaptchaCode());
    }

    private void checkUserStatus(User user) {
        if (user.isBlocked()) {
            throw new Forbidden(CodeError.USER_BLOCKED_BY_SYSTEM);
        }
        if (user.isDeleted()) {
            throw new Forbidden(CodeError.USER_DELETED_BY_SYSTEM);
        }
    }

    private TokenResponse generateTokens(User user) {
        String access  = jwtService.generateAccessToken(user);
        String refresh = jwtService.generateRefreshToken(user);
        tokenStorage.saveRefreshToken(refresh, user.getId());

        return new TokenResponse()
                .accessToken(access)
                .refreshToken(refresh);
    }

    @Transactional
    public void resetPassword(PasswordChangeDto dto) {
        if (dto.getNewPassword1() != null && !dto.getNewPassword1().equals(dto.getNewPassword2())) {
            log.info("New password is not match");
            throw new BadRequest(CodeError.PASSWORDS_NOT_MATCH);
        }
        UUID userId = SecurityUtils.getCurrentUserId();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFound(CodeError.USER_NOT_FOUND));

        if (!passwordEncoder.matches(dto.getOldPassword(), user.getPassword())) {
            throw new BadRequest(CodeError.CURRENT_PASSWORD_INVALID);
        }
        if (passwordEncoder.matches(dto.getNewPassword1(), user.getPassword())) {
            throw new BadRequest(CodeError.PASSWORD_MATCHES_OLD);
        }
        user.setPassword(passwordEncoder.encode(dto.getNewPassword1()));
    }

    @Transactional
    public void deleteUser(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFound(CodeError.USER_NOT_FOUND));
        user.setDeleted(true);
    }

    @Transactional
    public void verifyEmail(String token) {
        emailVerificationTokenService.verifyToken(token);
    }

    @Transactional
    public void resendVerificationEmail(String email) {
        userRepository.findByEmail(email)
                .filter(user -> !user.isEmailVerified())
                .ifPresent(this::sendVerificationEmail);
    }

    private void sendVerificationEmail(User user) {
        String token = emailVerificationTokenService.createToken(user);
        String link = linkBuilder.createEmailVerificationLink(token);

        notificationProducer.sendEmailVerificationEvent(
                user.getEmail(),
                link
        );
    }
}

