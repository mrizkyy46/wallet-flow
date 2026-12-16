package com.walletflow.transaction.messaging.stream;

import com.walletflow.transaction.messaging.event.TransactionCompletedEvent;
import org.apache.kafka.streams.processor.api.FixedKeyProcessor;
import org.apache.kafka.streams.processor.api.FixedKeyProcessorContext;
import org.apache.kafka.streams.processor.api.FixedKeyRecord;
import org.apache.kafka.streams.state.KeyValueStore;

public class EventDeduplicationProcessor
        implements FixedKeyProcessor<
        String,
        TransactionCompletedEvent,
        TransactionCompletedEvent
        > {

    public static final String STORE_NAME =
            "processed-transaction-events";

    private FixedKeyProcessorContext<
            String,
            TransactionCompletedEvent
            > context;

    private KeyValueStore<String, Long> store;

    @Override
    public void init(
            FixedKeyProcessorContext<
                    String,
                    TransactionCompletedEvent
                    > context
    ) {
        this.context = context;
        this.store = context.getStateStore(STORE_NAME);
    }

    @Override
    public void process(
            FixedKeyRecord<String, TransactionCompletedEvent> record
    ) {
        Long existing = store.putIfAbsent(
                record.key(),
                record.timestamp()
        );

        if (existing == null) {
            context.forward(record);
        }
    }
}