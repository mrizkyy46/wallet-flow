package com.walletflow.transaction.history.repository;

import com.walletflow.transaction.history.entity.TransactionEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface TransactionEntryRepository
        extends JpaRepository<TransactionEntry, UUID> {
}