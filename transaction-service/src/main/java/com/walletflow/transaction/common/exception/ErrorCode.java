package com.walletflow.transaction.common.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {
    TRANSACTION_NOT_FOUND(HttpStatus.NOT_FOUND, "Transaction Not Found"),
    INVALID_DATE_RANGE(HttpStatus.BAD_REQUEST, "Start date must not be after end date"),
    ACCESS_DENIED(HttpStatus.FORBIDDEN, "Access Denied");

    private final HttpStatus httpStatus;
    private final String message;
}
