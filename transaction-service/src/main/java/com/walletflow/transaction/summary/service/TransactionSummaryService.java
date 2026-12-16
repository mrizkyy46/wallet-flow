package com.walletflow.transaction.summary.service;

import com.walletflow.transaction.messaging.event.TransactionSummaryEvent;
import com.walletflow.transaction.summary.repository.TransactionSummaryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TransactionSummaryService {

    private final TransactionSummaryRepository repository;

    @Transactional
    public int save(TransactionSummaryEvent event) {

        return repository.upsertSummary(
                event.transactionType(),
                event.windowStart(),
                event.windowEnd(),
                event.totalTransactions(),
                event.totalAmount()
        );
    }
}