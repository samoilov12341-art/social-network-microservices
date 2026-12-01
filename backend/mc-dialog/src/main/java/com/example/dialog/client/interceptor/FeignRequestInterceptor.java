package com.example.dialog.client.interceptor;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Set;

@Slf4j
@Component
public class FeignRequestInterceptor implements RequestInterceptor {

    private static final Set<String> CLIENTS_WITH_MANUAL_AUTH = Set.of("mc-auth");

    @Override
    public void apply(RequestTemplate template) {
        String target = template.feignTarget().name();

        if (target != null && CLIENTS_WITH_MANUAL_AUTH.contains(target)) {
            log.debug("Skipping automatic authorization for client: {}", target);
            return;
        }

        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();

        if (!(attributes instanceof ServletRequestAttributes servletAttributes)) {
            log.debug("No HTTP request context for Feign client: {}", target);
            return;
        }

        String authorization = servletAttributes
                .getRequest()
                .getHeader(HttpHeaders.AUTHORIZATION);

        if (authorization == null || authorization.isBlank()) {
            log.warn("Authorization header is missing for Feign client: {}", target);
            return;
        }

        template.header(HttpHeaders.AUTHORIZATION, authorization);

        log.debug("Authorization header propagated to Feign client: {}", target);
    }
}
