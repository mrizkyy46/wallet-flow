package com.walletflow.transaction.common.exception;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new TestController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void shouldHandleBusinessException() throws Exception {
        mockMvc.perform(get("/test/business"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errorCode")
                        .value("TRANSACTION_NOT_FOUND"))
                .andExpect(jsonPath("$.message")
                        .value("Transaction not found"))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    @Test
    void shouldHandleValidationException() throws Exception {
        String request = """
                {
                    "name": "",
                    "amount": -10000
                }
                """;

        mockMvc.perform(post("/test/validation")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errorCode")
                        .value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.errors.name")
                        .value("Name is required"))
                .andExpect(jsonPath("$.errors.amount")
                        .value("Amount must be positive"));
    }

    @Test
    void shouldHandleMalformedJson() throws Exception {
        mockMvc.perform(post("/test/validation")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid-json}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode")
                        .value("INVALID_REQUEST_BODY"));
    }

    @Test
    void shouldHandleInvalidParameter() throws Exception {
        mockMvc.perform(get("/test/parameter/invalid-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode")
                        .value("INVALID_PARAMETER"));
    }

    @RestController
    static class TestController {

        @GetMapping("/test/business")
        public void businessException() {
            throw new BusinessException(ErrorCode.TRANSACTION_NOT_FOUND);
        }

        @PostMapping("/test/validation")
        public void validation(
                @Valid @RequestBody TestRequest request
        ) {
        }

        @GetMapping("/test/parameter/{id}")
        public void parameter(@PathVariable("id") UUID id) {
        }
    }

    record TestRequest(
            @NotBlank(message = "Name is required")
            String name,

            @Positive(message = "Amount must be positive")
            BigDecimal amount
    ) {
    }
}