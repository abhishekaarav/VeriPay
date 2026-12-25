package com.veripay.payments.exception;

import org.springframework.http.HttpStatus;

public class ApiError extends RuntimeException {
    private final HttpStatus status;

    public ApiError(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus status() {
        return status;
    }

    public static ApiError missing() {
        return new ApiError(HttpStatus.NOT_FOUND, "Resource not found");
    }

    public static ApiError conflict(String message) {
        return new ApiError(HttpStatus.CONFLICT, message);
    }

    public static ApiError invalid(String message) {
        return new ApiError(HttpStatus.BAD_REQUEST, message);
    }
}
