package com.payflow.wallet.wallet.domain;

import java.time.Instant;
import java.util.UUID;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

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

/*AllArgsConstructor on JPA entities creates 3 problems:


  

  
JPA-managed fields shouldn't be set by callers: id (@GeneratedValue), version (@Version), and createdAt/updatedAt (@CreatedDate/@LastModifiedDate) are controlled by Hibernate and Spring Data Auditing. Exposing them in a constructor lets callers pass null or corrupt */

/**
 * Immutable append-only audit record in "ledger_entries" capturing each DEBIT or CREDIT
 * for a transaction along with the wallet's resulting balance snapshot.
 */
@Entity
@Table(name = "ledger_entries")
@EntityListeners(AuditingEntityListener.class)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LedgerEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "transaction_id", nullable = false, updatable = false)
    private UUID transactionId;

    @Column(name = "wallet_id", nullable = false, updatable = false)
    private UUID walletId;

    @Enumerated(EnumType.STRING)
    @Column(name = "entry_type", nullable = false, updatable = false, length = 10)
    private LedgerEntryType entryType;

    @Column(nullable = false, updatable = false)
    private long amount;

    @Column(name = "balance_after", nullable = false, updatable = false)
    private long balanceAfter;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /** Creates an immutable ledger entry linking a transaction, wallet, direction, amount, and balance_after. */
    public LedgerEntry(
            UUID transactionId,
            UUID walletId,
            LedgerEntryType entryType,
            long amount,
            long balanceAfter) {
        this.transactionId = transactionId;
        this.walletId = walletId;
        this.entryType = entryType;
        this.amount = amount;
        this.balanceAfter = balanceAfter;
    }
}
