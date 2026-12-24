package com.veripay.wallet;

import org.springframework.http.HttpStatus;

class ApiException extends RuntimeException {
    private final HttpStatus status;

    ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    HttpStatus status() {
        return status;
    }

    static ApiException invalidOtp() {
        return new ApiException(HttpStatus.BAD_REQUEST, "Invalid, expired or already used OTP");
    }

    static ApiException unauthorized() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "Invalid credentials or refresh token");
    }

    static ApiException conflict() {
        return new ApiException(HttpStatus.CONFLICT, "Email or VPA already in use");
    }
}
