package com.walletflow.wallet.account.service;

import com.walletflow.wallet.account.entity.Wallet;
import com.walletflow.wallet.account.entity.WalletStatus;
import com.walletflow.wallet.account.mapper.WalletMapper;
import com.walletflow.wallet.account.repository.WalletRepository;
import com.walletflow.wallet.common.exception.BusinessException;
import com.walletflow.wallet.common.exception.ErrorCode;
import com.walletflow.wallet.user.entity.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WalletServiceTest {

    @Mock
    private WalletRepository walletRepository;

    @Spy
    private WalletMapper walletMapper = new WalletMapper();

    @InjectMocks
    private WalletService walletService;

    @Test
    void shouldReturnWalletSuccessfully() {
        UUID userId = UUID.randomUUID();
        UUID walletId = UUID.randomUUID();

        User user = mock(User.class);
        Wallet wallet = mock(Wallet.class);

        when(user.getId()).thenReturn(userId);
        when(user.getFullName()).thenReturn("Muhamad Rizky");
        when(user.isActive()).thenReturn(true);

        when(wallet.getId()).thenReturn(walletId);
        when(wallet.getUser()).thenReturn(user);
        when(wallet.getBalance()).thenReturn(BigDecimal.ZERO);
        when(wallet.getStatus()).thenReturn(WalletStatus.ACTIVE);

        when(walletRepository.findByUser_Id(userId))
                .thenReturn(Optional.of(wallet));

        var response = walletService.getWallet(userId);

        assertEquals(walletId, response.walletId());
        assertEquals(userId, response.userId());
        assertEquals("Muhamad Rizky", response.fullName());
        assertEquals(WalletStatus.ACTIVE, response.status());

        verify(walletRepository).findByUser_Id(userId);
    }

    @Test
    void shouldReturnBalanceSuccessfully() {
        UUID userId = UUID.randomUUID();
        UUID walletId = UUID.randomUUID();

        User user = mock(User.class);
        Wallet wallet = mock(Wallet.class);

        when(user.isActive()).thenReturn(true);
        when(wallet.getUser()).thenReturn(user);
        when(wallet.getId()).thenReturn(walletId);
        when(wallet.getBalance())
                .thenReturn(new BigDecimal("500000.00"));

        when(walletRepository.findByUser_Id(userId))
                .thenReturn(Optional.of(wallet));

        var response = walletService.getBalance(userId);

        assertEquals(walletId, response.walletId());
        assertEquals(
                0,
                new BigDecimal("500000.00")
                        .compareTo(response.balance())
        );
    }

    @Test
    void shouldThrowExceptionWhenWalletNotFound() {
        UUID userId = UUID.randomUUID();

        when(walletRepository.findByUser_Id(userId))
                .thenReturn(Optional.empty());

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> walletService.getWallet(userId)
        );

        assertEquals(
                ErrorCode.WALLET_NOT_FOUND,
                exception.getErrorCode()
        );
    }

    @Test
    void shouldThrowExceptionWhenUserInactive() {
        UUID userId = UUID.randomUUID();

        User user = mock(User.class);
        Wallet wallet = mock(Wallet.class);

        when(user.isActive()).thenReturn(false);
        when(wallet.getUser()).thenReturn(user);

        when(walletRepository.findByUser_Id(userId))
                .thenReturn(Optional.of(wallet));

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> walletService.getBalance(userId)
        );

        assertEquals(
                ErrorCode.USER_INACTIVE,
                exception.getErrorCode()
        );
    }
}