package com.payflow.wallet.wallet.domain;

import java.time.Instant;
import java.util.UUID;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import org.springframework.http.HttpStatus;

import com.payflow.wallet.common.exception.BusinessException;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Represents a user's wallet account in the "wallets" table, storing balances in minor units
 * (e.g., paise) with optimistic locking and enforced active/positive-balance rules.
 */
@Entity
@Table(name = "wallets")
/*
 * automatically populate createdt and updatedt
 * without using Instant.now()
 */
@EntityListeners(AuditingEntityListener.class)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Wallet {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id", nullable = false, unique = true)
    private UUID userId;

    @Column(nullable = false, length = 3)
    private String currency = "INR";

    @Column(nullable = false)
    private long balance = 0L;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private WalletStatus status = WalletStatus.ACTIVE;

    @Version
    @Column(nullable = false)
    private long version;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public Wallet(UUID userId, String currency) {
        this.userId = userId;
        this.currency = currency;
    }

    /** Adds a positive amount to an ACTIVE wallet (overflow-safe) and returns the new balance. */
    public long credit(long amount) {
        ensureActiveAndPositive(amount);
        this.balance = Math.addExact(this.balance, amount);
        return this.balance;
    }

    /** Subtracts a positive amount from an ACTIVE wallet after confirming sufficient funds. */
    public long debit(long amount) {
        ensureActiveAndPositive(amount);
        if (this.balance < amount) {
            throw new BusinessException("Insufficient wallet balance",
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "INSUFFICIENT_BALANCE");

        }
        this.balance -= amount;
        return this.balance;
    }

    /** Guards balance changes so only ACTIVE wallets accept strictly positive amounts. */
    private void ensureActiveAndPositive(long amount) {
        if (this.status != WalletStatus.ACTIVE) {
            throw new BusinessException(
                    "Wallet is not active",
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "WALLET_NOT_ACTIVE");
        }
        if (amount <= 0) {
            throw new BusinessException(
                    "Amount must be positive",
                    HttpStatus.BAD_REQUEST,
                    "INVALID_AMOUNT");
        }
    }

    /** Updates the wallet lifecycle status (e.g., ACTIVE, FROZEN, or CLOSED). */
    public void changeStatus(WalletStatus newStatus) {
        this.status = newStatus;
    }

}
