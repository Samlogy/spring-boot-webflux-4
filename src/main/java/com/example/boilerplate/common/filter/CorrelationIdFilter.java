package com.example.boilerplate.common.filter;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;
import reactor.util.context.Context;

import java.util.UUID;

/**
 * Propagates a correlation ID through the reactive Context so it is available
 * to any operator downstream via {@code Mono.deferContextual}. It also echoes
 * the ID back in the response header so callers can correlate log lines.
 */
@Component
@Order(1)
public class CorrelationIdFilter implements WebFilter {

    public static final String HEADER = "X-Correlation-ID";
    public static final String CTX_KEY = "X-Correlation-ID";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String id = exchange.getRequest().getHeaders().getFirst(HEADER);
        if (id == null || id.isBlank()) {
            id = UUID.randomUUID().toString();
        }
        final String correlationId = id;
        exchange.getResponse().getHeaders().add(HEADER, correlationId);

        return chain.filter(exchange)
                .contextWrite(Context.of(CTX_KEY, correlationId));
    }
}
