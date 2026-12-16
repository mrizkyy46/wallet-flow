package com.walletflow.wallet.account.controller;

import com.walletflow.wallet.account.dto.BalanceResponse;
import com.walletflow.wallet.account.dto.WalletResponse;
import com.walletflow.wallet.account.service.WalletService;
import com.walletflow.wallet.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/wallets")
@RequiredArgsConstructor
@Tag(
        name = "02 - Wallet",
        description = "Wallet information and balance inquiry"
)
public class WalletController {

    private final WalletService walletService;

    @Operation(summary = "Get current wallet information")
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<WalletResponse>> getWallet(
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Wallet retrieved successfully",
                        walletService.getWallet(userId)
                )
        );
    }

    @Operation(summary = "Get current wallet balance")
    @GetMapping("/me/balance")
    public ResponseEntity<ApiResponse<BalanceResponse>> getBalance(
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Balance retrieved successfully",
                        walletService.getBalance(userId)
                )
        );
    }
}