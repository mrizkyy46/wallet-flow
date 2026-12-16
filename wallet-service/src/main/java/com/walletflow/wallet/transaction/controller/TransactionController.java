package com.walletflow.wallet.transaction.controller;

import com.walletflow.wallet.common.response.ApiResponse;
import com.walletflow.wallet.transaction.dto.TopUpRequest;
import com.walletflow.wallet.transaction.dto.TransactionCommand;
import com.walletflow.wallet.transaction.dto.TransactionResponse;
import com.walletflow.wallet.transaction.dto.TransferRequest;
import com.walletflow.wallet.transaction.entity.TransactionType;
import com.walletflow.wallet.transaction.service.TransactionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/wallets")
@RequiredArgsConstructor
public class TransactionController {

    private final TransactionService transactionService;

    @PostMapping("/top-up")
    public ResponseEntity<ApiResponse<TransactionResponse>> topUp(
            @AuthenticationPrincipal Jwt jwt,
            @RequestHeader(
                    value = "Idempotency-Key",
                    required = false
            ) String idempotencyKey,
            @Valid @RequestBody TopUpRequest request
    ) {
        TransactionCommand command = new TransactionCommand(
                UUID.fromString(jwt.getSubject()),
                UUID.fromString(jwt.getClaimAsString("walletId")),
                null,
                TransactionType.TOP_UP,
                request.amount(),
                request.description(),
                idempotencyKey
        );

        TransactionResponse response =
                transactionService.process(command);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Top up successful",
                        response
                )
        );
    }

    @PostMapping("/transfer")
    public ResponseEntity<ApiResponse<TransactionResponse>> transfer(
            @AuthenticationPrincipal Jwt jwt,
            @RequestHeader(
                    value = "Idempotency-Key",
                    required = false
            ) String idempotencyKey,
            @Valid @RequestBody TransferRequest request
    ) {
        TransactionCommand command = new TransactionCommand(
                UUID.fromString(jwt.getSubject()),
                UUID.fromString(jwt.getClaimAsString("walletId")),
                request.destinationWalletId(),
                TransactionType.TRANSFER,
                request.amount(),
                request.description(),
                idempotencyKey
        );

        TransactionResponse response =
                transactionService.process(command);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Transfer successful",
                        response
                )
        );
    }
}