package com.walletflow.wallet.account.entity;

import com.walletflow.wallet.common.exception.BusinessException;
import com.walletflow.wallet.common.exception.ErrorCode;
import com.walletflow.wallet.user.entity.User;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "wallets")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Wallet {

    private static final BigDecimal MAX_BALANCE =
            new BigDecimal("99999999999999999.99");
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal balance;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private WalletStatus status;
    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public Wallet(User user) {
        this.user = user;
        this.balance = BigDecimal.ZERO;
        this.status = WalletStatus.ACTIVE;
    }

    public void credit(BigDecimal amount) {
        validateAmount(amount);

        BigDecimal newBalance = balance.add(amount);

        if (newBalance.compareTo(MAX_BALANCE) > 0) {
            throw new BusinessException(
                    ErrorCode.BALANCE_LIMIT_EXCEEDED
            );
        }

        this.balance = newBalance;
    }

    public void debit(BigDecimal amount) {
        validateAmount(amount);

        if (balance.compareTo(amount) < 0) {
            throw new BusinessException(
                    ErrorCode.INSUFFICIENT_BALANCE
            );
        }

        this.balance = balance.subtract(amount);
    }

    public boolean isActive() {
        return status == WalletStatus.ACTIVE;
    }

    private void validateAmount(BigDecimal amount) {
        if (amount == null
                || amount.signum() <= 0
                || amount.scale() > 2) {

            throw new BusinessException(
                    ErrorCode.INVALID_AMOUNT
            );
        }
    }
}
