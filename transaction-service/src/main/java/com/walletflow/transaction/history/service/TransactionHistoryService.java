package com.walletflow.transaction.history.service;

import com.walletflow.transaction.history.entity.EntryType;
import com.walletflow.transaction.history.entity.TransactionEntry;
import com.walletflow.transaction.history.entity.TransactionType;
import com.walletflow.transaction.history.repository.ProcessedEventRepository;
import com.walletflow.transaction.history.repository.TransactionEntryRepository;
import com.walletflow.transaction.messaging.event.TransactionCompletedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class TransactionHistoryService {

    private static final String EVENT_TYPE = "TRANSACTION_COMPLETED";

    private final ProcessedEventRepository processedEventRepository;
    private final TransactionEntryRepository transactionEntryRepository;

    @Transactional
    public boolean process(TransactionCompletedEvent event) {

        validateEvent(event);

        int inserted = processedEventRepository.insertIfAbsent(
                event.eventId(),
                event.transactionId(),
                EVENT_TYPE
        );

        if (inserted == 0) {
            log.info(
                    "Duplicate event skipped: eventId={}",
                    event.eventId()
            );

            return false;
        }

        TransactionType type =
                TransactionType.valueOf(event.transactionType());

        List<TransactionEntry> entries = switch (type) {

            case TOP_UP -> List.of(
                    createEntry(
                            event,
                            event.walletId(),
                            null,
                            type,
                            EntryType.CREDIT
                    )
            );

            case TRANSFER -> List.of(
                    createEntry(
                            event,
                            event.walletId(),
                            event.destinationWalletId(),
                            type,
                            EntryType.DEBIT
                    ),

                    createEntry(
                            event,
                            event.destinationWalletId(),
                            event.walletId(),
                            type,
                            EntryType.CREDIT
                    )
            );
        };

        transactionEntryRepository.saveAll(entries);

        return true;
    }

    private TransactionEntry createEntry(
            TransactionCompletedEvent event,
            UUID walletId,
            UUID counterpartyWalletId,
            TransactionType transactionType,
            EntryType entryType
    ) {
        return new TransactionEntry(
                event.eventId(),
                walletId,
                counterpartyWalletId,
                transactionType,
                entryType,
                event.amount(),
                event.description(),
                event.transactionAt()
        );
    }

    private void validateEvent(TransactionCompletedEvent event) {

        Objects.requireNonNull(event, "Event is required");
        Objects.requireNonNull(event.eventId(), "Event ID is required");
        Objects.requireNonNull(event.transactionId(), "Transaction ID is required");
        Objects.requireNonNull(event.walletId(), "Wallet ID is required");
        Objects.requireNonNull(event.transactionAt(), "Transaction time is required");
        Objects.requireNonNull(event.transactionType(), "Transaction type is required");

        if (event.amount() == null
                || event.amount().signum() <= 0
                || event.amount().scale() > 2) {

            throw new IllegalArgumentException(
                    "Invalid transaction amount"
            );
        }

        TransactionType type =
                TransactionType.valueOf(event.transactionType());

        if (type == TransactionType.TRANSFER
                && (event.destinationWalletId() == null
                || event.walletId().equals(event.destinationWalletId()))) {

            throw new IllegalArgumentException(
                    "Invalid destination wallet"
            );
        }

        if (type == TransactionType.TOP_UP
                && event.destinationWalletId() != null) {

            throw new IllegalArgumentException(
                    "Top up must not contain a destination wallet"
            );
        }
    }
}