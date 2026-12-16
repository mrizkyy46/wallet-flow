package com.walletflow.wallet.account.service;

import com.walletflow.wallet.account.dto.BalanceResponse;
import com.walletflow.wallet.account.dto.WalletResponse;
import com.walletflow.wallet.account.entity.Wallet;
import com.walletflow.wallet.account.mapper.WalletMapper;
import com.walletflow.wallet.account.repository.WalletRepository;
import com.walletflow.wallet.common.exception.BusinessException;
import com.walletflow.wallet.common.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WalletService {

    private final WalletRepository walletRepository;
    private final WalletMapper walletMapper;

    public WalletResponse getWallet(UUID userId) {
        Wallet wallet = findWalletByUserId(userId);

        return walletMapper.toResponse(wallet);
    }

    public BalanceResponse getBalance(UUID userId) {
        Wallet wallet = findWalletByUserId(userId);

        return walletMapper.toBalanceResponse(wallet);
    }

    private Wallet findWalletByUserId(UUID userId) {
        Wallet wallet = walletRepository.findByUser_Id(userId)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.WALLET_NOT_FOUND
                ));

        if (!wallet.getUser().isActive()) {
            throw new BusinessException(
                    ErrorCode.USER_INACTIVE
            );
        }

        return wallet;
    }
}