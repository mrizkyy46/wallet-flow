package com.walletflow.wallet.account.mapper;

import com.walletflow.wallet.account.dto.BalanceResponse;
import com.walletflow.wallet.account.dto.WalletResponse;
import com.walletflow.wallet.account.entity.Wallet;
import org.springframework.stereotype.Component;

@Component
public class WalletMapper {

    public WalletResponse toResponse(Wallet wallet) {
        return new WalletResponse(
                wallet.getId(),
                wallet.getUser().getId(),
                wallet.getUser().getFullName(),
                wallet.getBalance(),
                wallet.getStatus(),
                wallet.getCreatedAt(),
                wallet.getUpdatedAt()
        );
    }

    public BalanceResponse toBalanceResponse(Wallet wallet) {
        return new BalanceResponse(
                wallet.getId(),
                wallet.getBalance()
        );
    }
}