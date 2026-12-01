package com.example.dialog.config;

import com.example.dialog.exeption.DialogException;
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
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

@Configuration
@Slf4j
@RequiredArgsConstructor
public class FeignConfig implements ErrorDecoder {

    private final ObjectMapper objectMapper;

    @Override
    public Exception decode(String methodKey, Response response) {

        HttpStatus status = HttpStatus.resolve(response.status());
        if (status == null) {
            status = HttpStatus.INTERNAL_SERVER_ERROR;
        }

        String responseBody = "";

        try {
            if (response.body() != null) {
                try (InputStream inputStream = response.body().asInputStream()) {
                    responseBody = new String(
                            inputStream.readAllBytes(),
                            StandardCharsets.UTF_8
                    );
                }
            }
        } catch (IOException e) {
            log.error("Failed to read Feign error response", e);
        }

        log.error(
                "Feign request failed: method={}, url={}, status={}, body={}",
                methodKey,
                response.request().url(),
                response.status(),
                responseBody.isBlank() ? "<empty>" : responseBody
        );

        CodeError code = CodeError.UNKNOWN_ERROR;

        if (!responseBody.isBlank()) {
            try {
                JsonNode body = objectMapper.readTree(responseBody);
                String codeValue = body.path("code").asText("");

                if (!codeValue.isBlank()) {
                    try {
                        code = CodeError.valueOf(codeValue);
                    } catch (IllegalArgumentException e) {
                        log.warn("Unknown CodeError returned by Feign: {}", codeValue);
                    }
                }
            } catch (IOException e) {
                log.warn("Feign error response is not valid JSON");
            }
        }

        return new DialogException(status, code);
    }
}
