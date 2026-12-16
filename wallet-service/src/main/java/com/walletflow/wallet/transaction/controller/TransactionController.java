package com.walletflow.wallet.transaction.controller;

import com.walletflow.wallet.common.response.ApiResponse;
import com.walletflow.wallet.transaction.dto.TopUpRequest;
import com.walletflow.wallet.transaction.dto.TransactionCommand;
import com.walletflow.wallet.transaction.dto.TransactionResponse;
import com.walletflow.wallet.transaction.dto.TransferRequest;
import com.walletflow.wallet.transaction.entity.TransactionType;
import com.walletflow.wallet.transaction.service.TransactionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(
        name = "03 - Transaction",
        description = "Wallet top-up and fund transfer"
)
public class TransactionController {

    private final TransactionService transactionService;

    @Operation(
            summary = "Top up wallet balance",
            description = """
                Add funds to the authenticated user's wallet.

                A unique Idempotency-Key header is required
                to prevent duplicate transactions.
                """
    )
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

    @Operation(
            summary = "Transfer funds",
            description = """
                Transfer funds to another wallet.

                Supports idempotency, balance validation
                and pessimistic locking to prevent double spending.
                """
    )
    @PostMapping("/transfer")
    public ResponseEntity<ApiResponse<TransactionResponse>> transfer(
            @AuthenticationPrincipal Jwt jwt,
            @Parameter(
                    description = "Unique transaction request identifier",
                    required = true,
                    example = "550e8400-e29b-41d4-a716-446655440000"
            )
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