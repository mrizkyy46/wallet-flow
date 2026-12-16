package com.walletflow.wallet.common.response;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(boolean success, String message, T data, String errorCode, Map<String, String> errors,
                             Instant timestamp) {
    public static <T> ApiResponse<T> success(String message, T data) {
        return new ApiResponse<>(true, message, data, null, null, Instant.now());
    }

    public static ApiResponse<Void> success(String message) {
        return new ApiResponse<>(true, message, null, null, null, Instant.now());
    }

    public static ApiResponse<Void> error(String message, String errorCode) {
        return new ApiResponse<>(false, message, null, errorCode, null, Instant.now());
    }

    public static ApiResponse<Void> validationError(Map<String, String> errors) {
        return new ApiResponse<>(false, "Validation failed", null, "VALIDATION_ERROR", Map.copyOf(errors), Instant.now());
    }
}
