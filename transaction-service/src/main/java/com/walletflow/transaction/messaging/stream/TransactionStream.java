package com.walletflow.transaction.messaging.stream;

import com.walletflow.transaction.messaging.event.TransactionCompletedEvent;
import com.walletflow.transaction.messaging.event.TransactionSummaryEvent;
import lombok.RequiredArgsConstructor;
import org.apache.kafka.common.serialization.Serde;
import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.common.utils.Bytes;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.kstream.*;
import org.apache.kafka.streams.state.Stores;
import org.apache.kafka.streams.state.WindowStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.time.Instant;

@Configuration
@RequiredArgsConstructor
public class TransactionStream {

    private final ObjectMapper objectMapper;

    @Bean(name = "transactionAggregationStream")
    public KStream<String, TransactionCompletedEvent> transactionStream(
            StreamsBuilder builder,

            @Value("${app.kafka.topics.transaction-completed}")
            String inputTopic,

            @Value("${app.kafka.topics.transaction-summary}")
            String outputTopic
    ) {

        Serde<String> stringSerde = Serdes.String();

        Serde<TransactionCompletedEvent> eventSerde =
                jsonSerde(TransactionCompletedEvent.class);

        Serde<TransactionAggregate> aggregateSerde =
                jsonSerde(TransactionAggregate.class);

        builder.addStateStore(
                Stores.keyValueStoreBuilder(
                        Stores.persistentKeyValueStore(
                                EventDeduplicationProcessor.STORE_NAME
                        ),
                        Serdes.String(),
                        Serdes.Long()
                )
        );

        KStream<String, TransactionCompletedEvent> source =
                builder.stream(
                        inputTopic,
                        Consumed.with(stringSerde, eventSerde)
                                .withTimestampExtractor(
                                        (record, partitionTime) -> {
                                            var event =
                                                    (TransactionCompletedEvent)
                                                            record.value();

                                            return event.transactionAt()
                                                    .toEpochMilli();
                                        }
                                )
                );

        KStream<String, TransactionCompletedEvent> uniqueEvents =
                source.selectKey(
                                (key, event) -> event.eventId().toString()
                        )
                        .repartition(
                                Repartitioned.with(stringSerde, eventSerde)
                                        .withName("transaction-by-event-id")
                        )
                        .processValues(
                                EventDeduplicationProcessor::new,
                                EventDeduplicationProcessor.STORE_NAME
                        );

        KTable<Windowed<String>, TransactionAggregate> aggregation =
                uniqueEvents
                        .groupBy(
                                (key, event) -> event.transactionType(),
                                Grouped.with(stringSerde, eventSerde)
                        )
                        .windowedBy(
                                TimeWindows.ofSizeAndGrace(
                                        Duration.ofMinutes(1),
                                        Duration.ofHours(24)
                                )
                        )
                        .aggregate(
                                TransactionAggregate::empty,

                                (key, event, aggregate) ->
                                        aggregate.add(event.amount()),

                                Materialized
                                        .<String, TransactionAggregate,
                                                WindowStore<Bytes, byte[]>>
                                                as("transaction-summary-store")
                                        .withKeySerde(stringSerde)
                                        .withValueSerde(aggregateSerde)
                                        .withCachingDisabled()
                        );

        aggregation.toStream()
                .mapValues((window, aggregate) -> {

                    TransactionSummaryEvent summary =
                            new TransactionSummaryEvent(
                                    window.key(),
                                    Instant.ofEpochMilli(
                                            window.window().start()
                                    ),
                                    Instant.ofEpochMilli(
                                            window.window().end()
                                    ),
                                    aggregate.totalTransactions(),
                                    aggregate.totalAmount()
                            );

                    return objectMapper.writeValueAsString(summary);
                })
                .selectKey(
                        (window, value) ->
                                window.key()
                                        + ":"
                                        + window.window().start()
                )
                .to(
                        outputTopic,
                        Produced.with(stringSerde, stringSerde)
                );

        return source;
    }

    private <T> Serde<T> jsonSerde(Class<T> type) {

        return Serdes.serdeFrom(
                (topic, value) -> value == null
                        ? null
                        : objectMapper.writeValueAsBytes(value),

                (topic, data) -> data == null
                        ? null
                        : objectMapper.readValue(data, type)
        );
    }
}