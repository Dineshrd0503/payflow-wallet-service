package com.payflow.wallet.payment.domain;

import java.time.Instant;
import java.util.UUID;

import org.springframework.data.annotation.CreatedDate;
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
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Represents a payment record in the "transactions" table with a unique idempotency key
 * and enforced PENDING -> COMPLETED | FAILED lifecycle transitions.
 */
@Entity
@Table(name="transactions")
@EntityListeners(AuditingEntityListener.class)
@Getter
@NoArgsConstructor(access=AccessLevel.PROTECTED)
public class Transaction {
    @Id
    @GeneratedValue(strategy=GenerationType.UUID)
    private UUID id;

    @Column(name="idempotency_key",nullable = false,updatable = false,
        unique=true,length = 100
    )
    private String idempotencyKey;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false,updatable = false,length = 30)
    private TransactionType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false,length=30)
    private TransactionStatus status=TransactionStatus.PENDING;

    @Column(nullable=false,updatable = false)
    private long amount;

    @Column(nullable = false,updatable = false,length = 3)
    private String currency="INR";

     @Column(name = "source_wallet_id", updatable = false)
    private UUID sourceWalletId;

    @Column(name = "target_wallet_id", updatable = false)
    private UUID targetWalletId;

    @Column(length=255)
    private String description;

    @CreatedDate
    @Column(name="created_at",nullable = false,updatable = false)
    private Instant createdAt;

     public Transaction(
            String idempotencyKey,
            TransactionType type,
            long amount,
            String currency,
            UUID sourceWalletId,
            UUID targetWalletId,
            String description) {
        if (amount <= 0) {
            throw new BusinessException(
                    "Transaction amount must be positive",
                    HttpStatus.BAD_REQUEST,
                    "INVALID_AMOUNT");
        }
        this.idempotencyKey = idempotencyKey;
        this.type = type;
        this.status = TransactionStatus.PENDING;
        this.amount = amount;
        this.currency = currency;
        this.sourceWalletId = sourceWalletId;
        this.targetWalletId = targetWalletId;
        this.description = description;
    }

     /** Factory helper for wallet top-ups (no source wallet). */
    public static Transaction topUp(
            String idempotencyKey,
            UUID targetWalletId,
            long amount,
            String currency,
            String description) {
        return new Transaction(
                idempotencyKey, TransactionType.TOPUP, amount, currency, null, targetWalletId, description);
    }

      /** Factory helper for peer-to-peer transfers between two wallets. */
    public static Transaction transfer(
            String idempotencyKey,
            UUID sourceWalletId,
            UUID targetWalletId,
            long amount,
            String currency,
            String description) {
        return new Transaction(
                idempotencyKey, TransactionType.P2P_TRANSFER, amount, currency, sourceWalletId, targetWalletId, description);
    }

      /** Factory helper for refund transactions between two wallets. */
    public static Transaction refund(
            String idempotencyKey,
            UUID sourceWalletId,
            UUID targetWalletId,
            long amount,
            String currency,
            String description) {
        return new Transaction(
                idempotencyKey, TransactionType.REFUND, amount, currency, sourceWalletId, targetWalletId, description);
    }

      /** Transitions a PENDING transaction to COMPLETED. */
    public void markCompleted() {
        ensurePending();
        this.status = TransactionStatus.COMPLETED;
    }

    /** Transitions a PENDING transaction to FAILED. */
    public void markFailed() {
        ensurePending();
        this.status = TransactionStatus.FAILED;
    }

     /** Ensures the transaction is still PENDING before applying a terminal state transition. */
     private void ensurePending() {
        if (this.status != TransactionStatus.PENDING) {
            throw new BusinessException(
                    "Transaction is already in terminal state: " + this.status,
                    HttpStatus.CONFLICT,
                    "INVALID_TRANSACTION_STATE");
        }
    }



    


}
