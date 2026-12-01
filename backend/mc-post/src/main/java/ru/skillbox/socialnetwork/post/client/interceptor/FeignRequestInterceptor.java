package ru.skillbox.socialnetwork.post.client.interceptor;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Set;

@Slf4j
@Component
public class FeignRequestInterceptor implements RequestInterceptor {
    private static final Set<String> CLIENTS_WITH_MANUAL_AUTH = Set.of("mc-auth");

    @Override
    public void apply(RequestTemplate template) {
        String target = template.feignTarget().name();
        log.debug("=== FeignRequestInterceptor.apply() START ===");
        log.debug("Target client: {}", target);

        if (target != null && CLIENTS_WITH_MANUAL_AUTH.contains(target)) {
            log.debug("Skipping automatic authorization for client: {}", target);
            return;
        }

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();

        if (auth == null) {
            log.warn("In FeignRequestInterceptor auth = null!");
            return;
        }

        Object credentials = auth.getCredentials();
        if (credentials == null) {
            log.warn("Credentials are null for client: {}", target);
            return;
        }

        String token = credentials.toString();
        if (token.isBlank()) {
            log.warn("Got empty or blank token for client: {}", target);
            return;
        }
        log.debug("Token length: {} chars", token.length());

        template.header("Authorization", token);
        log.debug("Authorization header PROPAGATED to Feign client: {}", target);
    }

}
