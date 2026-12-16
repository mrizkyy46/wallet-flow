package com.walletflow.transaction.messaging.consumer;

import com.walletflow.transaction.history.service.TransactionHistoryService;
import com.walletflow.transaction.messaging.event.TransactionCompletedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@Component
@RequiredArgsConstructor
public class TransactionConsumer {

    private final ObjectMapper objectMapper;
    private final TransactionHistoryService transactionHistoryService;

    @KafkaListener(
            topics = "${app.kafka.topics.transaction-completed}"
    )
    public void consume(ConsumerRecord<String, String> record) {

        TransactionCompletedEvent event = objectMapper.readValue(
                record.value(),
                TransactionCompletedEvent.class
        );

        log.info(
                "Event received: eventId={}, partition={}, offset={}",
                event.eventId(),
                record.partition(),
                record.offset()
        );

        boolean processed =
                transactionHistoryService.process(event);

        if (processed) {
            log.info(
                    "Transaction processed: transactionId={}, type={}",
                    event.transactionId(),
                    event.transactionType()
            );

            log.info(
                    "Notification: transaction {} completed successfully",
                    event.transactionId()
            );
        }
    }
}