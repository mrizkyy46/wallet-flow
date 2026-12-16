package com.walletflow.wallet.auth.dto;

import com.walletflow.wallet.account.entity.Wallet;
import com.walletflow.wallet.user.entity.Role;
import com.walletflow.wallet.user.entity.User;

import java.util.UUID;

public record ProfileResponse(
        UUID userId,
        UUID walletId,
        String fullName,
        String email,
        Role role
) {

    public static ProfileResponse from(User user, Wallet wallet) {
        return new ProfileResponse(
                user.getId(),
                wallet.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole()
        );
    }
}