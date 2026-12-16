package com.walletflow.wallet.common.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {
    //Authentication
    INVALID_CREDENTIAL(HttpStatus.UNAUTHORIZED, "Invalid email or password"),
    EMAIL_ALREADY_EXIST(HttpStatus.CONFLICT, "Email already exist"),
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "User not found"),
    USER_INACTIVE(HttpStatus.FORBIDDEN, "User account is inactive"),
    INVALID_PASSWORD_LENGTH(HttpStatus.BAD_REQUEST, "Password must not exceed 72 bytes"),

    //Wallet
    WALLET_NOT_FOUND(HttpStatus.NOT_FOUND, "Wallet not found"),
    WALLET_NOT_ACTIVE(HttpStatus.FORBIDDEN, "Wallet is not active"),
    INSUFFICIENT_BALANCE(HttpStatus.UNPROCESSABLE_CONTENT, "Insufficient Balance"),

    //Transaction
    INVALID_AMOUNT(HttpStatus.BAD_REQUEST, "Transaction amount must be greater than zero"),
    SELF_TRANSFER_NOT_ALLOWED(HttpStatus.BAD_REQUEST, "Transfer to the same wallet is not allowed"),
    IDEMPOTENCY_CONFLICT(HttpStatus.CONFLICT, "Idempotency key already used with a different request"),
    DESTINATION_WALLET_NOT_FOUND(HttpStatus.NOT_FOUND, "Destination wallet not found"),
    DESTINATION_WALLET_NOT_ACTIVE(HttpStatus.UNPROCESSABLE_CONTENT, "Destination wallet is not active"),
    INVALID_IDEMPOTENCY_KEY(HttpStatus.BAD_REQUEST, "Invalid idempotency key"),
    BALANCE_LIMIT_EXCEEDED(HttpStatus.UNPROCESSABLE_CONTENT, "Wallet balance limit exceeded");

    private final HttpStatus httpStatus;
    private final String message;
}
