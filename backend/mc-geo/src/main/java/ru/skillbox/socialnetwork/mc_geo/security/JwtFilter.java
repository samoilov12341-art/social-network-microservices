package ru.skillbox.socialnetwork.mc_geo.security;

import feign.FeignException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
@ConditionalOnExpression("${app.check-jwt:true}")
@RequiredArgsConstructor
@Slf4j
public class JwtFilter extends OncePerRequestFilter {

    private static final String HTTP_JWT_HEADER = "Authorization";

    private final AuthClient authClient;

    private static final List<String> PUBLIC_URLS = List.of();

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return HttpMethod.OPTIONS.matches(request.getMethod())
                || PUBLIC_URLS.contains(path)
                || "/actuator/health".equals(path)
                || "/actuator/info".equals(path)
                || "/actuator/prometheus".equals(path)
                || "/webjars/swagger-ui".equals(path)
                || "/swagger-ui".equals(path)
                || "/swagger-resources".equals(path)
                || "/v3/api-docs".equals(path)
                || path.startsWith("/v3/api-docs/");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String header = request.getHeader(HTTP_JWT_HEADER);
        try {
            if (header == null || header.isBlank() || !header.startsWith("Bearer ")) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                return;
            }
            if (!isValid(header)) {
                response.setHeader(HTTP_JWT_HEADER, "Invalid");
                response.sendError(HttpStatus.UNAUTHORIZED.value());
                return;
            }
            Authentication auth = new UsernamePasswordAuthenticationToken(
                    null,
                    null,
                    List.of());
            SecurityContextHolder.getContext().setAuthentication(auth);

            filterChain.doFilter(request, response);
        } catch (Exception e) {
            SecurityContextHolder.clearContext();
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }
    }

    private boolean isValid(String token) {
        if (token == null) {
            return false;
        }
        try {
            return authClient.validateToken(token);

        } catch (FeignException ex) {
            log.error("Token validation failed while calling mc-auth", ex);
            return false;
        }
    }
}
