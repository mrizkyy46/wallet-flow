package com.walletflow.wallet.outbox.scheduler;

import com.walletflow.wallet.outbox.service.OutboxPublisher;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OutboxScheduler {

    private static final int BATCH_SIZE = 20;

    private final OutboxPublisher outboxPublisher;

    @Scheduled(
            fixedDelayString = "${app.outbox.poll-interval}"
    )
    public void publishPendingEvents() {

        for (int i = 0; i < BATCH_SIZE; i++) {

            boolean processed = outboxPublisher.publishNext();

            if (!processed) {
                break;
            }
        }
    }
}