package com.example.boilerplate.common.exception;

import org.springframework.http.HttpStatus;

public abstract class AppException extends RuntimeException {

    private final HttpStatus status;
    private final String errorCode;

    protected AppException(HttpStatus status, String errorCode, String message) {
        super(message);
        this.status = status;
        this.errorCode = errorCode;
    }

    public HttpStatus getStatus() { return status; }
    public String getErrorCode() { return errorCode; }

    // ── Concrete subtypes ──────────────────────────────────────────────────

    public static class ResourceNotFoundException extends AppException {
        public ResourceNotFoundException(String resource, Object id) {
            super(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND",
                    resource + " not found with id: " + id);
        }
    }

    public static class ConflictException extends AppException {
        public ConflictException(String message) {
            super(HttpStatus.CONFLICT, "CONFLICT", message);
        }
    }

    public static class BadRequestException extends AppException {
        public BadRequestException(String message) {
            super(HttpStatus.BAD_REQUEST, "BAD_REQUEST", message);
        }
    }

    public static class UnauthorizedException extends AppException {
        public UnauthorizedException(String message) {
            super(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", message);
        }
    }

    public static class ForbiddenException extends AppException {
        public ForbiddenException(String message) {
            super(HttpStatus.FORBIDDEN, "FORBIDDEN", message);
        }
    }
}
