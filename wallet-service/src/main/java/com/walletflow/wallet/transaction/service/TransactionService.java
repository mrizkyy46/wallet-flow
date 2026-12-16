package com.walletflow.wallet.transaction.service;

import com.walletflow.wallet.account.entity.Wallet;
import com.walletflow.wallet.account.repository.WalletRepository;
import com.walletflow.wallet.common.exception.BusinessException;
import com.walletflow.wallet.common.exception.ErrorCode;
import com.walletflow.wallet.outbox.service.OutboxService;
import com.walletflow.wallet.transaction.dto.TransactionCommand;
import com.walletflow.wallet.transaction.dto.TransactionResponse;
import com.walletflow.wallet.transaction.entity.TransactionType;
import com.walletflow.wallet.transaction.entity.WalletTransaction;
import com.walletflow.wallet.transaction.repository.TransactionRepository;
import com.walletflow.wallet.transaction.strategy.TransactionStrategy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class TransactionService {

    private final WalletRepository walletRepository;
    private final TransactionRepository transactionRepository;
    private final Map<TransactionType, TransactionStrategy> strategies;
    private final OutboxService outboxService;

    public TransactionService(
            WalletRepository walletRepository,
            TransactionRepository transactionRepository,
            List<TransactionStrategy> strategies,
            OutboxService outboxService
    ) {
        this.walletRepository = walletRepository;
        this.transactionRepository = transactionRepository;
        this.outboxService = outboxService;

        this.strategies = strategies.stream()
                .collect(Collectors.toUnmodifiableMap(
                        TransactionStrategy::getType,
                        Function.identity()
                ));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public TransactionResponse process(TransactionCommand command) {

        validateIdempotencyKey(command.idempotencyKey());

        validateDestination(command);

        Map<UUID, Wallet> wallets = lockWallets(command);

        Wallet sourceWallet = wallets.get(command.walletId());

        validateSourceWallet(sourceWallet, command.userId());

        var existingTransaction = transactionRepository
                .findByWalletIdAndIdempotencyKey(
                        command.walletId(),
                        command.idempotencyKey()
                );

        if (existingTransaction.isPresent()) {
            return handleExistingTransaction(
                    existingTransaction.get(),
                    command
            );
        }

        if (!sourceWallet.isActive()) {
            throw new BusinessException(
                    ErrorCode.WALLET_NOT_ACTIVE
            );
        }

        Wallet destinationWallet =
                command.destinationWalletId() == null
                        ? null
                        : wallets.get(command.destinationWalletId());

        TransactionStrategy strategy =
                strategies.get(command.transactionType());

        strategy.execute(
                sourceWallet,
                destinationWallet,
                command.amount()
        );

        WalletTransaction transaction = new WalletTransaction(
                sourceWallet.getId(),
                command.destinationWalletId(),
                command.idempotencyKey(),
                command.transactionType(),
                command.amount(),
                command.description()
        );

        WalletTransaction savedTransaction =
                transactionRepository.saveAndFlush(transaction);

        outboxService.saveTransactionEvent(savedTransaction);

        return TransactionResponse.from(savedTransaction);
    }

    private Map<UUID, Wallet> lockWallets(
            TransactionCommand command
    ) {
        List<UUID> walletIds =
                command.destinationWalletId() == null
                        ? List.of(command.walletId())
                        : List.of(
                        command.walletId(),
                        command.destinationWalletId()
                );

        return walletRepository.findAllByIdForUpdate(walletIds)
                .stream()
                .collect(Collectors.toMap(
                        Wallet::getId,
                        Function.identity()
                ));
    }

    private void validateSourceWallet(
            Wallet wallet,
            UUID userId
    ) {
        if (wallet == null
                || !wallet.getUser().getId().equals(userId)) {

            throw new BusinessException(
                    ErrorCode.WALLET_NOT_FOUND
            );
        }

        if (!wallet.getUser().isActive()) {
            throw new BusinessException(
                    ErrorCode.USER_INACTIVE
            );
        }
    }

    private void validateDestination(TransactionCommand command) {

        if (command.transactionType() == TransactionType.TRANSFER
                && command.walletId().equals(
                command.destinationWalletId()
        )) {

            throw new BusinessException(
                    ErrorCode.SELF_TRANSFER_NOT_ALLOWED
            );
        }
    }

    private void validateIdempotencyKey(String key) {

        if (key == null || key.isBlank() || key.length() > 100) {
            throw new BusinessException(
                    ErrorCode.INVALID_IDEMPOTENCY_KEY
            );
        }
    }

    private TransactionResponse handleExistingTransaction(
            WalletTransaction existing,
            TransactionCommand command
    ) {
        boolean samePayload =
                existing.getTransactionType()
                        == command.transactionType()

                        && existing.getAmount()
                        .compareTo(command.amount()) == 0

                        && Objects.equals(
                        existing.getDestinationWalletId(),
                        command.destinationWalletId()
                )

                        && Objects.equals(
                        existing.getDescription(),
                        command.description()
                );

        if (!samePayload) {
            throw new BusinessException(
                    ErrorCode.IDEMPOTENCY_CONFLICT
            );
        }

        return TransactionResponse.from(existing);
    }
}