package com.walletflow.wallet.account.entity;

import com.walletflow.wallet.common.exception.BusinessException;
import com.walletflow.wallet.common.exception.ErrorCode;
import com.walletflow.wallet.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class WalletTest {

    private Wallet wallet;

    @BeforeEach
    void setUp() {
        User user = new User(
                "Muhamad Rizky",
                "rizky@example.com",
                "dummy_hash"
        );

        wallet = new Wallet(user);
    }

    @Test
    void shouldInitializeWithZeroBalance() {
        assertEquals(0, wallet.getBalance().signum());
        assertTrue(wallet.isActive());
    }

    @Test
    void shouldCreditBalanceSuccessfully() {
        wallet.credit(new BigDecimal("500000.00"));

        assertEquals(
                0,
                new BigDecimal("500000.00")
                        .compareTo(wallet.getBalance())
        );
    }

    @Test
    void shouldDebitBalanceSuccessfully() {
        wallet.credit(new BigDecimal("500000.00"));
        wallet.debit(new BigDecimal("150000.00"));

        assertEquals(
                0,
                new BigDecimal("350000.00")
                        .compareTo(wallet.getBalance())
        );
    }

    @Test
    void shouldAllowDebitEntireBalance() {
        wallet.credit(new BigDecimal("100000"));
        wallet.debit(new BigDecimal("100000"));

        assertEquals(0, wallet.getBalance().signum());
    }

    @Test
    void shouldRejectInsufficientBalance() {
        wallet.credit(new BigDecimal("50000"));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> wallet.debit(new BigDecimal("100000"))
        );

        assertEquals(
                ErrorCode.INSUFFICIENT_BALANCE,
                exception.getErrorCode()
        );

        assertEquals(
                0,
                new BigDecimal("50000")
                        .compareTo(wallet.getBalance())
        );
    }

    @Test
    void shouldRejectNegativeAmount() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> wallet.credit(new BigDecimal("-50000"))
        );

        assertEquals(
                ErrorCode.INVALID_AMOUNT,
                exception.getErrorCode()
        );
    }

    @Test
    void shouldRejectZeroAmount() {
        assertThrows(
                BusinessException.class,
                () -> wallet.credit(BigDecimal.ZERO)
        );
    }

    @Test
    void shouldRejectInvalidDecimalPrecision() {
        assertThrows(
                BusinessException.class,
                () -> wallet.credit(new BigDecimal("100.999"))
        );
    }

    @Test
    void shouldRejectBalanceOverflow() {
        wallet.credit(
                new BigDecimal("99999999999999999.99")
        );

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> wallet.credit(new BigDecimal("0.01"))
        );

        assertEquals(
                ErrorCode.BALANCE_LIMIT_EXCEEDED,
                exception.getErrorCode()
        );
    }
}