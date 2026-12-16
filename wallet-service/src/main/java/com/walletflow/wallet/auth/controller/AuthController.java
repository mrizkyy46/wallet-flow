package com.walletflow.wallet.auth.controller;

import com.walletflow.wallet.auth.dto.AuthResponse;
import com.walletflow.wallet.auth.dto.LoginRequest;
import com.walletflow.wallet.auth.dto.ProfileResponse;
import com.walletflow.wallet.auth.dto.RegisterRequest;
import com.walletflow.wallet.auth.service.AuthService;
import com.walletflow.wallet.common.response.ApiResponse;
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
public class AuthController {

    private final AuthService authService;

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