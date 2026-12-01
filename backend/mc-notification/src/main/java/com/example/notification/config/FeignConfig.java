package com.example.notification.config;

import com.example.notification.exceptions.NotificationException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.Response;
import feign.codec.ErrorDecoder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import ru.skillbox.socialnetwork.common.kafka.enums.CodeError;

import java.io.IOException;

@Configuration
@Slf4j
@RequiredArgsConstructor
public class FeignConfig implements ErrorDecoder {

    private final ObjectMapper objectMapper;

    @Override
    public Exception decode(String methodKey, Response response) {

        HttpStatus status = HttpStatus.valueOf(response.status());
        try {
            if (response.body() == null) {
                return new NotificationException(status, CodeError.UNKNOWN_ERROR);
            }
            JsonNode body = objectMapper.readTree(response.body().asInputStream());

            String codeValue = body.path("code").asText(null);
            CodeError code = CodeError.valueOf(codeValue);

            log.warn("Feign error in method: {}, status: {}, code: {}",
                    methodKey,
                    status,
                    code);

            return new NotificationException(status, code);
        } catch (IOException | IllegalArgumentException e) {
            log.error("Failed to decode Feign error", e);
            return new NotificationException(status, CodeError.UNKNOWN_ERROR);
        }
    }
}