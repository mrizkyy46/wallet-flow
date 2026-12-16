package com.walletflow.wallet.account.repository;

import com.walletflow.wallet.account.entity.Wallet;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WalletRepository extends JpaRepository<Wallet, UUID> {
    @EntityGraph(attributePaths = "user")
    Optional<Wallet> findByUser_Id(UUID userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT w
            FROM Wallet w
            WHERE w.id IN :walletIds
            ORDER BY w.id
            """)
    List<Wallet> findAllByIdForUpdate(
            @Param("walletIds") Collection<UUID> walletIds
    );
}
