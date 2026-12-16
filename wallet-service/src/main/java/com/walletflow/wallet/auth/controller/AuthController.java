package com.walletflow.wallet.auth.controller;

import com.walletflow.wallet.auth.dto.AuthResponse;
import com.walletflow.wallet.auth.dto.LoginRequest;
import com.walletflow.wallet.auth.dto.ProfileResponse;
import com.walletflow.wallet.auth.dto.RegisterRequest;
import com.walletflow.wallet.auth.service.AuthService;
import com.walletflow.wallet.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Tag(
        name = "01 - Authentication",
        description = "User registration and JWT authentication"
)
public class AuthController {

    private final AuthService authService;

    @Operation(
            summary = "Register a new user",
            description = "Create a user account and its associated wallet."
    )
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<ProfileResponse>> register(
            @Valid @RequestBody RegisterRequest request
    ) {
        ProfileResponse response = authService.register(request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(
                        "Registration successful",
                        response
                ));
    }

    @Operation(
            summary = "User login",
            description = "Authenticate credentials and generate a JWT access token."
    )
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(
            @Valid @RequestBody LoginRequest request
    ) {
        AuthResponse response = authService.login(request);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Login successful",
                        response
                )
        );
    }

    @Operation(
            summary = "Get authenticated user profile"
    )
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<ProfileResponse>> getProfile(
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Profile retrieved successfully",
                        authService.getProfile(userId)
                )
        );
    }

    @Operation(
            summary = "Logout",
            description = "Revoke the current JWT access token using Redis."
    )
    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(
            @AuthenticationPrincipal Jwt jwt
    ) {
        authService.logout(jwt);

        return ResponseEntity.ok(
                ApiResponse.success("Logout successful")
        );
    }
}