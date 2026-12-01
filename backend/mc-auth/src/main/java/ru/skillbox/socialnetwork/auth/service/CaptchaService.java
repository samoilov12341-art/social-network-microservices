package ru.skillbox.socialnetwork.auth.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import ru.skillbox.socialnetwork.auth.exception.BadRequest;
import ru.skillbox.socialnetwork.common.dto.CaptchaDto;
import ru.skillbox.socialnetwork.common.kafka.enums.CodeError;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class CaptchaService {

    private final StringRedisTemplate redisTemplate;
    @Value("${redis.prefix.captcha}")
    private String captchaPrefix;
    @Value("${redis.ttl.captcha-minutes}")
    private long captchaTtl;

    public CaptchaDto generate() {
        String code = RandomUtil.generateCode(5);
        String secret = UUID.randomUUID().toString();
        redisTemplate.opsForValue().set(
                captchaPrefix + secret,
                code,
                captchaTtl,
                TimeUnit.MINUTES);
        return new CaptchaDto()
                .secret(secret)
                .image(CaptchaUtil.generateBase64Image(code));
    }

    public void validateCaptcha(String secret, String code) {
        String saved = redisTemplate.opsForValue().get(captchaPrefix + secret);
        if (saved == null || code == null || !saved.equals(code)) {
            throw new BadRequest(CodeError.CAPTCHA_INVALID_OR_EXPIRED);
        }
        redisTemplate.delete(captchaPrefix + secret);
    }
}
