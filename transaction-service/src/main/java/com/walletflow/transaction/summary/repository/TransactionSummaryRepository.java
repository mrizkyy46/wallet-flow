package com.walletflow.transaction.summary.repository;

import com.walletflow.transaction.summary.entity.TransactionSummary;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public interface TransactionSummaryRepository
        extends JpaRepository<TransactionSummary, UUID> {

    @Modifying
    @Query(value = """
            INSERT INTO transaction_summaries (
                transaction_type,
                window_start,
                window_end,
                total_transactions,
                total_amount
            )
            VALUES (
                :transactionType,
                :windowStart,
                :windowEnd,
                :totalTransactions,
                :totalAmount
            )
            ON CONFLICT (window_start, transaction_type)
            DO UPDATE SET
                total_transactions = EXCLUDED.total_transactions,
                total_amount = EXCLUDED.total_amount,
                updated_at = CLOCK_TIMESTAMP()
            WHERE EXCLUDED.total_transactions
                > transaction_summaries.total_transactions
            """, nativeQuery = true)
    int upsertSummary(
            @Param("transactionType") String transactionType,
            @Param("windowStart") Instant windowStart,
            @Param("windowEnd") Instant windowEnd,
            @Param("totalTransactions") long totalTransactions,
            @Param("totalAmount") BigDecimal totalAmount
    );
}