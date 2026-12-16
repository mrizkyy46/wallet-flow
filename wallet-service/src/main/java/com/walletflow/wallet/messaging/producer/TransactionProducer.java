package com.walletflow.wallet.messaging.producer;

import com.walletflow.wallet.messaging.event.TransactionCompletedEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Component
public class TransactionProducer {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final String topic;

    public TransactionProducer(
            KafkaTemplate<String, String> kafkaTemplate,
            ObjectMapper objectMapper,
            @Value("${app.kafka.topics.transaction-completed}")
            String topic
    ) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.topic = topic;
    }

    public void publish(TransactionCompletedEvent event)
            throws ExecutionException,
            InterruptedException,
            TimeoutException {

        String key = event.walletId().toString();

        String payload =
                objectMapper.writeValueAsString(event);

        kafkaTemplate.send(topic, key, payload)
                .get(20, TimeUnit.SECONDS);
    }
}