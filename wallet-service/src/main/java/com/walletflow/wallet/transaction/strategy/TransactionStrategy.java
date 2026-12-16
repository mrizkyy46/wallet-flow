package com.walletflow.wallet.transaction.strategy;

import com.walletflow.wallet.account.entity.Wallet;
import com.walletflow.wallet.transaction.entity.TransactionType;

import java.math.BigDecimal;

public interface TransactionStrategy {

    TransactionType getType();

    void execute(
            Wallet sourceWallet,
            Wallet destinationWallet,
            BigDecimal amount
    );
}