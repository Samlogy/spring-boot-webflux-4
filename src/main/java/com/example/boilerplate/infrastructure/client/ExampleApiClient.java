package com.example.boilerplate.infrastructure.client;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.reactor.circuitbreaker.operator.CircuitBreakerOperator;
import io.github.resilience4j.reactor.retry.RetryOperator;
import io.github.resilience4j.retry.Retry;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Duration;

/**
 * Demonstrates the Resilience4j pattern for outbound WebClient calls:
 * timeout → circuit-breaker → retry, applied via reactive operators.
 *
 * <p>Order matters: timeout wraps the raw call, circuit-breaker tracks failures,
 * retry is outermost so it can open/close the breaker across attempts.</p>
 */
@Service
public class ExampleApiClient {

    private final WebClient webClient;
    private final CircuitBreaker circuitBreaker;
    private final Retry retry;

    public ExampleApiClient(
            WebClient webClient,
            CircuitBreaker exampleCircuitBreaker,
            Retry exampleRetry) {
        this.webClient = webClient;
        this.circuitBreaker = exampleCircuitBreaker;
        this.retry = exampleRetry;
    }

    public Mono<String> fetchResource(String id) {
        return webClient.get()
                .uri("/resources/{id}", id)
                .retrieve()
                .bodyToMono(String.class)
                .timeout(Duration.ofSeconds(5))
                .transformDeferred(CircuitBreakerOperator.of(circuitBreaker))
                .transformDeferred(RetryOperator.of(retry))
                .onErrorResume(throwable -> Mono.error(
                        new RuntimeException("Failed to fetch resource: " + id, throwable)));
    }
}
