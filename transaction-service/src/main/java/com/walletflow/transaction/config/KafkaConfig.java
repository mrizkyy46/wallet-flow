package com.walletflow.transaction.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafkaStreams;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
@EnableKafkaStreams
public class KafkaConfig {

    @Bean
    public NewTopic transactionSummaryTopic(
            @Value("${app.kafka.topics.transaction-summary}")
            String topicName
    ) {
        return TopicBuilder.name(topicName)
                .partitions(3)
                .replicas(1)
                .build();
    }

    @Bean
    public DefaultErrorHandler kafkaErrorHandler() {

        FixedBackOff backOff = new FixedBackOff(
                3000L,
                FixedBackOff.UNLIMITED_ATTEMPTS
        );

        return new DefaultErrorHandler(backOff);
    }
}