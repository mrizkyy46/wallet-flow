package com.walletflow.wallet.transaction.strategy;

import com.walletflow.wallet.account.entity.Wallet;
import com.walletflow.wallet.transaction.entity.TransactionType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class TopUpStrategy implements TransactionStrategy {

    @Override
    public TransactionType getType() {
        return TransactionType.TOP_UP;
    }

    @Override
    public void execute(
            Wallet sourceWallet,
            Wallet destinationWallet,
            BigDecimal amount
    ) {
        sourceWallet.credit(amount);
    }
}