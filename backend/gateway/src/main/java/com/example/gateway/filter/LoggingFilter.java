package com.example.gateway.filter;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Component
@Slf4j
public class LoggingFilter implements GlobalFilter, Ordered {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {

        String requestId = UUID.randomUUID().toString();

        String method = exchange.getRequest().getMethod().toString();
        String path = exchange.getRequest().getPath().toString();

        long start = System.currentTimeMillis();

        return chain.filter(exchange)
                .doFinally(signalType -> {
                    long time = System.currentTimeMillis() - start;

                    String status = exchange.getResponse().getStatusCode() != null
                            ? exchange.getResponse().getStatusCode().toString()
                            : "UNKNOWN";

                    log.info("[{}] {} {} -> {} ({} ms)",
                            requestId,
                            method,
                            path,
                            status,
                            time
                    );
                });
    }

    @Override
    public int getOrder() {
        return -1;
    }
}
