package com.walletflow.transaction.messaging.consumer;

import com.walletflow.transaction.messaging.event.TransactionSummaryEvent;
import com.walletflow.transaction.summary.service.TransactionSummaryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@Component
@RequiredArgsConstructor
public class TransactionSummaryConsumer {

    private final ObjectMapper objectMapper;
    private final TransactionSummaryService summaryService;

    @KafkaListener(
            topics = "${app.kafka.topics.transaction-summary}",
            groupId = "${app.kafka.groups.transaction-summary}"
    )
    public void consume(String payload) {

        TransactionSummaryEvent event = objectMapper.readValue(
                payload,
                TransactionSummaryEvent.class
        );

        int affectedRows = summaryService.save(event);

        log.info(
                "Summary processed: type={}, window={}, count={}, affectedRows={}",
                event.transactionType(),
                event.windowStart(),
                event.totalTransactions(),
                affectedRows
        );
    }
}