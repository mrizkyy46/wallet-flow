package com.walletflow.wallet.auth.service;

import com.walletflow.wallet.account.entity.Wallet;
import com.walletflow.wallet.account.repository.WalletRepository;
import com.walletflow.wallet.auth.dto.AuthResponse;
import com.walletflow.wallet.auth.dto.LoginRequest;
import com.walletflow.wallet.auth.dto.ProfileResponse;
import com.walletflow.wallet.auth.dto.RegisterRequest;
import com.walletflow.wallet.common.exception.BusinessException;
import com.walletflow.wallet.common.exception.ErrorCode;
import com.walletflow.wallet.security.JwtService;
import com.walletflow.wallet.security.TokenBlacklistService;
import com.walletflow.wallet.user.entity.User;
import com.walletflow.wallet.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final WalletRepository walletRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final TokenBlacklistService tokenBlacklistService;

    @Transactional
    public ProfileResponse register(RegisterRequest request) {

        String email = normalizeEmail(request.email());

        if (userRepository.existsByEmail(email)) {
            throw new BusinessException(
                    ErrorCode.EMAIL_ALREADY_EXIST
            );
        }

        validatePasswordLength(request.password());

        User user = new User(
                request.fullName().trim(),
                email,
                passwordEncoder.encode(request.password())
        );

        try {
            user = userRepository.saveAndFlush(user);

        } catch (DataIntegrityViolationException exception) {
            // Handle concurrent registration using the same email.
            if (exception.getCause()
                    instanceof org.hibernate.exception.ConstraintViolationException cause
                    && "uk_users_email".equals(cause.getConstraintName())) {

                throw new BusinessException(
                        ErrorCode.EMAIL_ALREADY_EXIST,
                        exception
                );
            }

            throw exception;
        }

        Wallet wallet = walletRepository.save(
                new Wallet(user)
        );

        return ProfileResponse.from(user, wallet);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {

        String email = normalizeEmail(request.email());

        validatePasswordLength(request.password());

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.INVALID_CREDENTIAL
                ));

        if (!passwordEncoder.matches(
                request.password(),
                user.getPasswordHash()
        )) {
            throw new BusinessException(
                    ErrorCode.INVALID_CREDENTIAL
            );
        }

        if (!user.isActive()) {
            throw new BusinessException(
                    ErrorCode.USER_INACTIVE
            );
        }

        Wallet wallet = walletRepository.findByUser_Id(user.getId())
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.WALLET_NOT_FOUND
                ));

        String token = jwtService.generateToken(user, wallet);

        return new AuthResponse(
                token,
                "Bearer",
                jwtService.getExpiration()
        );
    }

    @Transactional(readOnly = true)
    public ProfileResponse getProfile(UUID userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.USER_NOT_FOUND
                ));

        if (!user.isActive()) {
            throw new BusinessException(
                    ErrorCode.USER_INACTIVE
            );
        }

        Wallet wallet = walletRepository.findByUser_Id(userId)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.WALLET_NOT_FOUND
                ));

        return ProfileResponse.from(user, wallet);
    }

    public void logout(Jwt jwt) {
        tokenBlacklistService.revoke(jwt);
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private void validatePasswordLength(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BusinessException(
                    ErrorCode.INVALID_PASSWORD_LENGTH
            );
        }
    }
}