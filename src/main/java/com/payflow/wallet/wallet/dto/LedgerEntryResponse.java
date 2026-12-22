package com.payflow.wallet.wallet.dto;

import java.time.Instant;
import java.util.UUID;

import com.payflow.wallet.wallet.domain.LedgerEntry;
import com.payflow.wallet.wallet.domain.LedgerEntryType;

/**
 * Read-only representation of a single immutable double-entry ledger line.
 */
public record LedgerEntryResponse(UUID id, UUID transactionId, UUID walletId, LedgerEntryType entryType, long amount,
        long balanceAfter,
        Instant createdAt) {
    /** Maps a persisted LedgerEntry entity into a LedgerEntryResponse DTO. */
    public static LedgerEntryResponse from(LedgerEntry entry) {
        return new LedgerEntryResponse(entry.getId(), entry.getTransactionId(), entry.getWalletId(),
                entry.getEntryType(), entry.getAmount(), entry.getBalanceAfter(), entry.getCreatedAt());
    }

}
