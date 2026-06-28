package com.example.boilerplate.config;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import io.github.resilience4j.retry.RetryRegistry;
import io.github.resilience4j.timelimiter.TimeLimiter;
import io.github.resilience4j.timelimiter.TimeLimiterConfig;
import io.github.resilience4j.timelimiter.TimeLimiterRegistry;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * Resilience4j registries are defined as Spring beans so they can be injected into
 * any outbound client. Metrics are automatically published to Micrometer via
 * {@link io.github.resilience4j.micrometer.tagged.TaggedCircuitBreakerMetrics} etc.
 */
@Configuration
public class ResilienceConfig {

    @Bean
    public CircuitBreakerRegistry circuitBreakerRegistry(MeterRegistry meterRegistry) {
        CircuitBreakerConfig config = CircuitBreakerConfig.custom()
                .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
                .slidingWindowSize(10)
                .failureRateThreshold(50)
                .waitDurationInOpenState(Duration.ofSeconds(30))
                .permittedNumberOfCallsInHalfOpenState(3)
                .automaticTransitionFromOpenToHalfOpenEnabled(true)
                .build();

        CircuitBreakerRegistry registry = CircuitBreakerRegistry.of(config);
        io.github.resilience4j.micrometer.tagged.TaggedCircuitBreakerMetrics
                .ofCircuitBreakerRegistry(registry)
                .bindTo(meterRegistry);
        return registry;
    }

    @Bean
    public RetryRegistry retryRegistry(MeterRegistry meterRegistry) {
        RetryConfig config = RetryConfig.custom()
                .maxAttempts(3)
                .waitDuration(Duration.ofMillis(500))
                .retryExceptions(java.io.IOException.class)
                .ignoreExceptions(
                        com.example.boilerplate.common.exception.AppException.class)
                .build();

        RetryRegistry registry = RetryRegistry.of(config);
        io.github.resilience4j.micrometer.tagged.TaggedRetryMetrics
                .ofRetryRegistry(registry)
                .bindTo(meterRegistry);
        return registry;
    }

    @Bean
    public TimeLimiterRegistry timeLimiterRegistry() {
        TimeLimiterConfig config = TimeLimiterConfig.custom()
                .timeoutDuration(Duration.ofSeconds(5))
                .cancelRunningFuture(true)
                .build();
        return TimeLimiterRegistry.of(config);
    }

    // ── Named instances for the example client ─────────────────────────────

    @Bean
    public CircuitBreaker exampleCircuitBreaker(CircuitBreakerRegistry registry) {
        return registry.circuitBreaker("example-api");
    }

    @Bean
    public Retry exampleRetry(RetryRegistry registry) {
        return registry.retry("example-api");
    }

    @Bean
    public TimeLimiter exampleTimeLimiter(TimeLimiterRegistry registry) {
        return registry.timeLimiter("example-api");
    }
}
