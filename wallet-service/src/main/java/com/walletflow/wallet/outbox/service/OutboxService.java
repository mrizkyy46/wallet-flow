package com.walletflow.wallet.outbox.service;

import com.walletflow.wallet.messaging.event.TransactionCompletedEvent;
import com.walletflow.wallet.outbox.entity.OutboxEvent;
import com.walletflow.wallet.outbox.repository.OutboxRepository;
import com.walletflow.wallet.transaction.entity.WalletTransaction;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OutboxService {

    private final OutboxRepository outboxRepository;

    @Transactional(propagation = Propagation.MANDATORY)
    public void saveTransactionEvent(
            WalletTransaction transaction
    ) {
        UUID eventId = UUID.randomUUID();

        TransactionCompletedEvent event =
                TransactionCompletedEvent.from(
                        eventId,
                        transaction
                );

        OutboxEvent outboxEvent = new OutboxEvent(event);

        outboxRepository.save(outboxEvent);
    }
}