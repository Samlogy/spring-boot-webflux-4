package com.example.boilerplate.common.filter;

import com.example.boilerplate.infrastructure.idempotency.IdempotencyKey;
import com.example.boilerplate.infrastructure.idempotency.IdempotencyKeyRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.net.URI;

/**
 * Enforces idempotency for POST requests that carry an {@code Idempotency-Key} header.
 *
 * <p>Flow: attempt to INSERT the key into the DB (unique constraint prevents duplicates).
 * If the INSERT succeeds the request is forwarded. If it fails with a duplicate-key
 * violation a 409 is returned immediately.</p>
 *
 * <p>Extension note: to replay the original response body on retries, store the
 * serialised response alongside the key and short-circuit here with that cached body.
 * This implementation returns 409 so callers know to check the resource state.</p>
 */
@Component
@Order(2)
public class IdempotencyFilter implements WebFilter {

    static final String IDEMPOTENCY_HEADER = "Idempotency-Key";

    private final IdempotencyKeyRepository repository;
    private final ObjectMapper objectMapper;

    public IdempotencyFilter(IdempotencyKeyRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        if (!HttpMethod.POST.equals(exchange.getRequest().getMethod())) {
            return chain.filter(exchange);
        }
        String key = exchange.getRequest().getHeaders().getFirst(IDEMPOTENCY_HEADER);
        if (key == null || key.isBlank()) {
            return chain.filter(exchange);
        }

        return repository.save(new IdempotencyKey(key))
                .then(chain.filter(exchange))
                .onErrorResume(DataIntegrityViolationException.class, e ->
                        rejectDuplicate(exchange, key));
    }

    private Mono<Void> rejectDuplicate(ServerWebExchange exchange, String key) {
        exchange.getResponse().setStatusCode(HttpStatus.CONFLICT);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_PROBLEM_JSON);
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT,
                "Request with Idempotency-Key '" + key + "' has already been processed.");
        problem.setTitle("Duplicate Request");
        problem.setInstance(URI.create(exchange.getRequest().getPath().value()));
        try {
            byte[] bytes = objectMapper.writeValueAsBytes(problem);
            DataBuffer buffer = exchange.getResponse().bufferFactory().wrap(bytes);
            return exchange.getResponse().writeWith(Mono.just(buffer));
        } catch (Exception ex) {
            return exchange.getResponse().setComplete();
        }
    }
}
