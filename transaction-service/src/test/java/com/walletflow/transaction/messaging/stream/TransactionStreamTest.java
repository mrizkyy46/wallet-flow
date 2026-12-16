package com.walletflow.transaction.messaging.stream;

import com.walletflow.transaction.messaging.event.TransactionCompletedEvent;
import com.walletflow.transaction.messaging.event.TransactionSummaryEvent;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.apache.kafka.streams.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Properties;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TransactionStreamTest {

    private final JsonMapper mapper = JsonMapper.builder().build();

    private TopologyTestDriver driver;
    private TestInputTopic<String, String> input;
    private TestOutputTopic<String, String> output;

    @BeforeEach
    void setUp() {

        StreamsBuilder builder = new StreamsBuilder();

        TransactionStream stream = new TransactionStream(mapper);

        stream.transactionStream(
                builder,
                "test-input",
                "test-output"
        );

        Properties properties = new Properties();

        properties.put(
                StreamsConfig.APPLICATION_ID_CONFIG,
                "test-" + UUID.randomUUID()
        );

        properties.put(
                StreamsConfig.BOOTSTRAP_SERVERS_CONFIG,
                "dummy:9092"
        );

        driver = new TopologyTestDriver(
                builder.build(),
                properties
        );

        input = driver.createInputTopic(
                "test-input",
                new StringSerializer(),
                new StringSerializer()
        );

        output = driver.createOutputTopic(
                "test-output",
                new StringDeserializer(),
                new StringDeserializer()
        );
    }

    @AfterEach
    void tearDown() {
        if (driver != null) {
            driver.close();
        }
    }

    @Test
    void shouldAggregateTransactionsInSameWindow() {

        send(UUID.randomUUID(), "100000", "2026-12-16T10:00:05Z");
        send(UUID.randomUUID(), "150000", "2026-12-16T10:00:30Z");

        var results = output.readValuesToList();

        var summary = mapper.readValue(
                results.getLast(),
                TransactionSummaryEvent.class
        );

        assertEquals(2L, summary.totalTransactions());

        assertEquals(
                0,
                new BigDecimal("250000")
                        .compareTo(summary.totalAmount())
        );
    }

    @Test
    void shouldIgnoreDuplicateEvent() {

        UUID eventId = UUID.randomUUID();

        send(eventId, "100000", "2026-12-16T10:00:05Z");
        send(eventId, "100000", "2026-12-16T10:00:05Z");

        var results = output.readValuesToList();

        assertEquals(1, results.size());

        var summary = mapper.readValue(
                results.getFirst(),
                TransactionSummaryEvent.class
        );

        assertEquals(1L, summary.totalTransactions());
    }

    @Test
    void shouldSeparateDifferentWindows() {

        send(UUID.randomUUID(), "100000", "2026-12-16T10:00:59Z");
        send(UUID.randomUUID(), "200000", "2026-12-16T10:01:00Z");

        var results = output.readValuesToList();

        assertEquals(2, results.size());

        var first = mapper.readValue(
                results.getFirst(),
                TransactionSummaryEvent.class
        );

        var second = mapper.readValue(
                results.getLast(),
                TransactionSummaryEvent.class
        );

        assertNotEquals(
                first.windowStart(),
                second.windowStart()
        );

        assertEquals(1L, first.totalTransactions());
        assertEquals(1L, second.totalTransactions());
    }

    private void send(
            UUID eventId,
            String amount,
            String timestamp
    ) {
        var event = new TransactionCompletedEvent(
                eventId,
                eventId,
                UUID.fromString(
                        "00000000-0000-0000-0000-000000000001"
                ),
                null,
                "TOP_UP",
                new BigDecimal(amount),
                "Stream testing",
                Instant.parse(timestamp)
        );

        input.pipeInput(
                event.walletId().toString(),
                mapper.writeValueAsString(event)
        );
    }
}