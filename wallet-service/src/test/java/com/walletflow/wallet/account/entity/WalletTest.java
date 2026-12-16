package com.walletflow.wallet.account.entity;

import com.walletflow.wallet.common.exception.BusinessException;
import com.walletflow.wallet.common.exception.ErrorCode;
import com.walletflow.wallet.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class WalletTest {

    private Wallet wallet;

    @BeforeEach
    void setUp() {
        User user = mock(User.class);
        wallet = new Wallet(user);
    }

    @Test
    void shouldCreateWalletWithZeroBalance() {
        assertEquals(
                0,
                BigDecimal.ZERO.compareTo(wallet.getBalance())
        );

        assertTrue(wallet.isActive());
    }

    @Test
    void shouldCreditBalanceSuccessfully() {
        wallet.credit(new BigDecimal("100000.00"));

        assertEquals(
                0,
                new BigDecimal("100000.00")
                        .compareTo(wallet.getBalance())
        );
    }

    @Test
    void shouldAccumulateMultipleCredits() {
        wallet.credit(new BigDecimal("100000"));
        wallet.credit(new BigDecimal("50000"));

        assertEquals(
                0,
                new BigDecimal("150000")
                        .compareTo(wallet.getBalance())
        );
    }

    @Test
    void shouldDebitBalanceSuccessfully() {
        wallet.credit(new BigDecimal("100000"));
        wallet.debit(new BigDecimal("30000"));

        assertEquals(
                0,
                new BigDecimal("70000")
                        .compareTo(wallet.getBalance())
        );
    }

    @Test
    void shouldAllowDebitEntireBalance() {
        wallet.credit(new BigDecimal("100000"));
        wallet.debit(new BigDecimal("100000"));

        assertEquals(
                0,
                BigDecimal.ZERO.compareTo(wallet.getBalance())
        );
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
                exception.errorCode
        );

        // Balance must remain unchanged.
        assertEquals(
                0,
                new BigDecimal("50000")
                        .compareTo(wallet.getBalance())
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1000", "100.123"})
    void shouldRejectInvalidCreditAmount(String amount) {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> wallet.credit(new BigDecimal(amount))
        );

        assertEquals(
                ErrorCode.INVALID_AMOUNT,
                exception.errorCode
        );

        assertEquals(
                0,
                BigDecimal.ZERO.compareTo(wallet.getBalance())
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1000", "100.123"})
    void shouldRejectInvalidDebitAmount(String amount) {
        wallet.credit(new BigDecimal("100000"));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> wallet.debit(new BigDecimal(amount))
        );

        assertEquals(
                ErrorCode.INVALID_AMOUNT,
                exception.errorCode
        );

        assertEquals(
                0,
                new BigDecimal("100000")
                        .compareTo(wallet.getBalance())
        );
    }

    @Test
    void shouldTransferBalanceBetweenWallets() {
        Wallet receiver = new Wallet(mock(User.class));

        wallet.credit(new BigDecimal("100000"));

        BigDecimal amount = new BigDecimal("30000");

        wallet.debit(amount);
        receiver.credit(amount);

        assertAll(
                () -> assertEquals(
                        0,
                        new BigDecimal("70000")
                                .compareTo(wallet.getBalance())
                ),
                () -> assertEquals(
                        0,
                        new BigDecimal("30000")
                                .compareTo(receiver.getBalance())
                ),
                () -> assertEquals(
                        0,
                        new BigDecimal("100000").compareTo(
                                wallet.getBalance()
                                        .add(receiver.getBalance())
                        )
                )
        );
    }

    @Test
    void shouldMaintainDecimalPrecision() {
        wallet.credit(new BigDecimal("0.10"));
        wallet.credit(new BigDecimal("0.20"));

        assertEquals(
                0,
                new BigDecimal("0.30")
                        .compareTo(wallet.getBalance())
        );
    }
}