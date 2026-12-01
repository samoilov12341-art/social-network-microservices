package ru.skillbox.socialnetwork.auth.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import ru.skillbox.socialnetwork.dto.RecoveryTokenData;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class TokenStorageService {

    private final RedisTemplate<String, String> redisTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${redis.prefix.refresh}")
    private String refreshPrefix;

    @Value("${redis.prefix.blacklist}")
    private String blacklistPrefix;

    @Value("${redis.prefix.recovery}")
    private String recoveryPrefix;

    @Value("${redis.ttl.refresh-days}")
    private long refreshTtlDays;

    @Value("${redis.ttl.recovery-hours}")
    private long recoveryTtlHours;

    public void saveRefreshToken(String token, UUID userId) {
        redisTemplate.opsForValue().set(
                refreshPrefix + token,
                userId.toString(),
                refreshTtlDays,
                TimeUnit.DAYS
        );
    }

    public String getUserIdByRefreshToken(String token) {
        return redisTemplate.opsForValue().get(refreshPrefix + token);
    }

    public void deleteRefreshToken(String token) {
        redisTemplate.delete(refreshPrefix + token);
    }

    public boolean isBlacklisted(String token) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(blacklistPrefix + token));
    }

    public void saveRecoveryToken(String token, UUID userId, String email) {
        RecoveryTokenData data = new RecoveryTokenData(userId.toString(), email);

        redisTemplate.opsForValue().set(recoveryPrefix + token,
                toJson(data),
                recoveryTtlHours,
                TimeUnit.HOURS
        );
    }

    public RecoveryTokenData getRecoveryToken(String token) {
        String value = redisTemplate.opsForValue()
                .get(recoveryPrefix + token);
        if (value == null) {
            return null;
        }

        return fromJson(value);
    }

    public void blacklistToken(String token, long ttlMillis) {
        if (ttlMillis > 0) {
            redisTemplate.opsForValue().set(
                    blacklistPrefix + token,
                    "true",
                    ttlMillis,
                    TimeUnit.MILLISECONDS
            );
        }
    }

    public void deleteRecoveryToken(String token) {
        redisTemplate.delete(recoveryPrefix + token);
    }

    private String toJson(RecoveryTokenData data) {
        try {
            return objectMapper.writeValueAsString(data);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private RecoveryTokenData fromJson(String json) {
        try {
            return objectMapper.readValue(json, RecoveryTokenData.class);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
