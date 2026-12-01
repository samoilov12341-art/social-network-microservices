package com.example.dialog.websocket;

import com.example.dialog.service.impl.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class WebSocketInterceptor implements HandshakeInterceptor {

    private final JwtService jwtService;

    @Override
    public boolean beforeHandshake(
            ServerHttpRequest request,
            ServerHttpResponse response,
            WebSocketHandler wsHandler,
            Map<String, Object> attributes) {
        String cookie = request.getHeaders().getFirst("Cookie");

        if (cookie == null || cookie.isBlank()) {
            return false;
        }
        String token = extractJwtFromCookie(cookie);
        if (token == null || token.isBlank()) {
            return false;
        }

        try {
            UUID userId = jwtService.validateAndExtractUserId("Bearer " + token);
            attributes.put("userId", userId);
            attributes.put("jwt", token);

            return true;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public void afterHandshake(
            ServerHttpRequest request,
            ServerHttpResponse response,
            WebSocketHandler wsHandler,
            Exception exception) {
    }

    private String extractJwtFromCookie(String cookie) {
        for (String part : cookie.split(";")) {
            part = part.trim();

            if (part.startsWith("jwt=")) {
                return part.substring(4);
            }
        }
        return null;
    }
}
