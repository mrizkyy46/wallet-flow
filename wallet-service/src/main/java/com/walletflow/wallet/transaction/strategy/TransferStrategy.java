package com.walletflow.wallet.transaction.strategy;

import com.walletflow.wallet.account.entity.Wallet;
import com.walletflow.wallet.common.exception.BusinessException;
import com.walletflow.wallet.common.exception.ErrorCode;
import com.walletflow.wallet.transaction.entity.TransactionType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class TransferStrategy implements TransactionStrategy {

    @Override
    public TransactionType getType() {
        return TransactionType.TRANSFER;
    }

    @Override
    public void execute(
            Wallet sourceWallet,
            Wallet destinationWallet,
            BigDecimal amount
    ) {
        if (destinationWallet == null) {
            throw new BusinessException(
                    ErrorCode.DESTINATION_WALLET_NOT_FOUND
            );
        }

        if (!destinationWallet.isActive()
                || !destinationWallet.getUser().isActive()) {
            throw new BusinessException(
                    ErrorCode.DESTINATION_WALLET_NOT_ACTIVE
            );
        }

        sourceWallet.debit(amount);
        destinationWallet.credit(amount);
    }
}