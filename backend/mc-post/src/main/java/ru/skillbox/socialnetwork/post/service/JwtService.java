package ru.skillbox.socialnetwork.post.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import ru.skillbox.socialnetwork.common.kafka.enums.CodeError;
import ru.skillbox.socialnetwork.post.client.AuthFeignClient;
import ru.skillbox.socialnetwork.post.exception.Unauthorized;

import java.util.Base64;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class JwtService {

    private final AuthFeignClient authFeignClient;
    private final ObjectMapper objectMapper;

    public boolean validateToken(String token) {
        if (token == null || token.isBlank()) {
            throw new Unauthorized(CodeError.TOKEN_IS_EMPTY);
        }
        if (!token.startsWith("Bearer ")) {
            throw new Unauthorized(CodeError.TOKEN_INVALID);
        }

        Boolean valid = authFeignClient.validate(token);
        if (valid == null || !valid) {
            throw new Unauthorized(CodeError.TOKEN_INVALID);
        }
        return valid;
    }

    public UUID validateAndExtractUserId(String authHeader) {
        validateToken(authHeader);

        String token = authHeader.substring(7);

        return extractUserId(token);
    }

    public UUID extractUserId(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length < 3) {
                    throw new Unauthorized(CodeError.TOKEN_INVALID);
            }

            byte[] decoded = Base64.getUrlDecoder().decode(parts[1]);
            JsonNode payload = objectMapper.readTree(decoded);
            JsonNode userIdNode = payload.get("userId");

            if (userIdNode == null || userIdNode.asText().isBlank()) {
                throw new Unauthorized(CodeError.TOKEN_ID_MISSING);
            }

            return UUID.fromString(userIdNode.asText());

        } catch (Exception e) {
            throw new Unauthorized(CodeError.CANNOT_PARSE_JWT);
        }
    }
}