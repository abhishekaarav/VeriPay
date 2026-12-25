package com.veripay.wallet.exception;

import org.springframework.http.HttpStatus;

public class ApiException extends RuntimeException {
    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus status() {
        return status;
    }

    public static ApiException invalidOtp() {
        return new ApiException(HttpStatus.BAD_REQUEST, "Invalid, expired or already used OTP");
    }

    public static ApiException unauthorized() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "Invalid credentials or refresh token");
    }

    public static ApiException conflict() {
        return new ApiException(HttpStatus.CONFLICT, "Email or VPA already in use");
    }
}
