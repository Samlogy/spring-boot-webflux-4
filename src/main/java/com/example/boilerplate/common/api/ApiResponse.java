package com.example.boilerplate.common.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.springframework.http.HttpStatus;
import reactor.util.context.ContextView;

import java.time.Instant;

/**
 * Envelope for all successful responses. Errors use RFC 9457 ProblemDetail instead
 * so HTTP tooling and monitoring systems get a standard shape for failures.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(
        int status,
        T data,
        String correlationId,
        Instant timestamp
) {
    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(HttpStatus.OK.value(), data, null, Instant.now());
    }

    public static <T> ApiResponse<T> ok(T data, ContextView ctx) {
        String correlationId = ctx.getOrDefault("X-Correlation-ID", null);
        return new ApiResponse<>(HttpStatus.OK.value(), data, correlationId, Instant.now());
    }

    public static <T> ApiResponse<T> created(T data) {
        return new ApiResponse<>(HttpStatus.CREATED.value(), data, null, Instant.now());
    }

    public static <T> ApiResponse<T> created(T data, ContextView ctx) {
        String correlationId = ctx.getOrDefault("X-Correlation-ID", null);
        return new ApiResponse<>(HttpStatus.CREATED.value(), data, correlationId, Instant.now());
    }
}
