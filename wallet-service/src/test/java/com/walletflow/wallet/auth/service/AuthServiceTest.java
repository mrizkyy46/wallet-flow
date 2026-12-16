package com.walletflow.wallet.auth.service;

import com.walletflow.wallet.account.entity.Wallet;
import com.walletflow.wallet.account.repository.WalletRepository;
import com.walletflow.wallet.auth.dto.AuthResponse;
import com.walletflow.wallet.auth.dto.LoginRequest;
import com.walletflow.wallet.auth.dto.RegisterRequest;
import com.walletflow.wallet.common.exception.BusinessException;
import com.walletflow.wallet.common.exception.ErrorCode;
import com.walletflow.wallet.security.JwtService;
import com.walletflow.wallet.security.TokenBlacklistService;
import com.walletflow.wallet.user.entity.User;
import com.walletflow.wallet.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private WalletRepository walletRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private TokenBlacklistService tokenBlacklistService;

    @InjectMocks
    private AuthService authService;

    private static final String EMAIL = "rizky@example.com";
    private static final String PASSWORD = "Password123!";
    private static final String HASH = "encoded-password";

    @Test
    void shouldLoginSuccessfully() {
        UUID userId = UUID.randomUUID();

        User user = mock(User.class);
        Wallet wallet = mock(Wallet.class);

        when(user.getId()).thenReturn(userId);
        when(user.getPasswordHash()).thenReturn(HASH);
        when(user.isActive()).thenReturn(true);

        when(userRepository.findByEmail(EMAIL))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches(PASSWORD, HASH))
                .thenReturn(true);

        when(walletRepository.findByUser_Id(userId))
                .thenReturn(Optional.of(wallet));

        when(jwtService.generateToken(user, wallet))
                .thenReturn("mock-jwt-token");

        when(jwtService.getExpiration())
                .thenReturn(1800L);

        AuthResponse response = authService.login(
                new LoginRequest(EMAIL, PASSWORD)
        );

        assertAll(
                () -> assertEquals(
                        "mock-jwt-token",
                        response.accessToken()
                ),
                () -> assertEquals("Bearer", response.tokenType()),
                () -> assertEquals(1800L, response.expiresIn())
        );

        verify(jwtService).generateToken(user, wallet);
    }

    @Test
    void shouldRejectLoginWhenEmailNotFound() {
        when(userRepository.findByEmail(EMAIL))
                .thenReturn(Optional.empty());

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> authService.login(
                        new LoginRequest(EMAIL, PASSWORD)
                )
        );

        assertEquals(
                ErrorCode.INVALID_CREDENTIAL,
                exception.errorCode
        );

        verifyNoInteractions(jwtService);
    }

    @Test
    void shouldRejectInvalidPassword() {
        User user = mock(User.class);

        when(user.getPasswordHash()).thenReturn(HASH);

        when(userRepository.findByEmail(EMAIL))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches(PASSWORD, HASH))
                .thenReturn(false);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> authService.login(
                        new LoginRequest(EMAIL, PASSWORD)
                )
        );

        assertEquals(
                ErrorCode.INVALID_CREDENTIAL,
                exception.errorCode
        );

        verifyNoInteractions(jwtService);
    }

    @Test
    void shouldRejectInactiveUser() {
        User user = mock(User.class);

        when(user.getPasswordHash()).thenReturn(HASH);
        when(user.isActive()).thenReturn(false);

        when(userRepository.findByEmail(EMAIL))
                .thenReturn(Optional.of(user));

        when(passwordEncoder.matches(PASSWORD, HASH))
                .thenReturn(true);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> authService.login(
                        new LoginRequest(EMAIL, PASSWORD)
                )
        );

        assertEquals(
                ErrorCode.USER_INACTIVE,
                exception.errorCode
        );

        verifyNoInteractions(jwtService);
    }

    @Test
    void shouldRejectDuplicateEmail() {
        RegisterRequest request = new RegisterRequest(
                "Muhamad Rizky",
                EMAIL,
                PASSWORD
        );

        when(userRepository.existsByEmail(EMAIL))
                .thenReturn(true);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> authService.register(request)
        );

        assertEquals(
                ErrorCode.EMAIL_ALREADY_EXIST,
                exception.errorCode
        );

        verify(userRepository, never()).saveAndFlush(any());
        verifyNoInteractions(walletRepository);
    }

    @Test
    void shouldNormalizeEmailBeforeLogin() {
        when(userRepository.findByEmail(EMAIL))
                .thenReturn(Optional.empty());

        assertThrows(
                BusinessException.class,
                () -> authService.login(
                        new LoginRequest(
                                "  RIZKY@EXAMPLE.COM  ",
                                PASSWORD
                        )
                )
        );

        verify(userRepository).findByEmail(EMAIL);
    }

    @Test
    void shouldRejectPasswordExceeding72Bytes() {
        String password = "a".repeat(73);

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> authService.login(
                        new LoginRequest(EMAIL, password)
                )
        );

        assertEquals(
                ErrorCode.INVALID_PASSWORD_LENGTH,
                exception.errorCode
        );

        verifyNoInteractions(userRepository);
    }

    @Test
    void shouldRevokeTokenWhenLogout() {
        Jwt jwt = mock(Jwt.class);

        authService.logout(jwt);

        verify(tokenBlacklistService).revoke(jwt);
    }
}