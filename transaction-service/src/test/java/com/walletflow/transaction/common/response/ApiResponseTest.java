package com.walletflow.transaction.common.response;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ApiResponseTest {

    @Test
    void shouldReturnSuccessWithData() {
        ApiResponse<String> response =
                ApiResponse.success("Success", "WalletFlow");

        assertTrue(response.success());
        assertEquals("Success", response.message());
        assertEquals("WalletFlow", response.data());
        assertNull(response.errorCode());
        assertNotNull(response.timestamp());
    }

    @Test
    void shouldReturnSuccessWithoutData() {
        ApiResponse<Void> response =
                ApiResponse.success("Success");

        assertTrue(response.success());
        assertNull(response.data());
    }

    @Test
    void shouldReturnErrorResponse() {
        ApiResponse<Void> response =
                ApiResponse.error("Resource not found", "NOT_FOUND");

        assertFalse(response.success());
        assertEquals("NOT_FOUND", response.errorCode());
        assertEquals("Resource not found", response.message());
        assertNull(response.data());
    }

    @Test
    void shouldReturnValidationError() {
        Map<String, String> errors = Map.of(
                "email", "Email is required"
        );

        ApiResponse<Void> response =
                ApiResponse.validationError(errors);

        assertFalse(response.success());
        assertEquals("VALIDATION_ERROR", response.errorCode());
        assertEquals(errors, response.errors());
    }
}
