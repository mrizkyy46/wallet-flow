package com.walletflow.wallet.outbox.service;

import com.walletflow.wallet.messaging.producer.TransactionProducer;
import com.walletflow.wallet.outbox.entity.OutboxEvent;
import com.walletflow.wallet.outbox.repository.OutboxRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class OutboxPublisher {

    private final OutboxRepository outboxRepository;
    private final TransactionProducer transactionProducer;
    private final int maxRetry;

    public OutboxPublisher(
            OutboxRepository outboxRepository,
            TransactionProducer transactionProducer,
            @Value("${app.outbox.max-retry}") int maxRetry
    ) {
        this.outboxRepository = outboxRepository;
        this.transactionProducer = transactionProducer;
        this.maxRetry = maxRetry;
    }

    @Transactional
    public boolean publishNext() {

        var pendingEvent =
                outboxRepository.findNextPendingEvent();

        if (pendingEvent.isEmpty()) {
            return false;
        }

        OutboxEvent event = pendingEvent.get();

        try {
            transactionProducer.publish(event.getPayload());

            event.markPublished();

            log.info(
                    "Outbox event published: eventId={}, transactionId={}",
                    event.getId(),
                    event.getTransactionId()
            );

        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Outbox publication interrupted",
                    exception
            );

        } catch (Exception exception) {
            event.markFailed(
                    exception.getClass().getSimpleName(),
                    maxRetry
            );

            log.error(
                    "Outbox publication failed: eventId={}, retryCount={}",
                    event.getId(),
                    event.getRetryCount(),
                    exception
            );
        }

        return true;
    }
}