package com.payflow.wallet.wallet.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.payflow.wallet.wallet.domain.LedgerEntry;

/**
 * Spring Data JPA repository for reading and appending immutable double-entry ledger lines.
 */
public interface LedgerEntryRepository extends JpaRepository<LedgerEntry,UUID> {

    /** Returns paginated ledger history for a wallet newest-first. */
    Page<LedgerEntry> findByWalletIdOrderByCreatedAtDesc(UUID walletId,Pageable pageable);

    /** Returns all DEBIT/CREDIT entries recorded for a specific transaction. */
    List<LedgerEntry> findByTransactionIdOrderByCreatedAtAsc(UUID transactionId);
    

}
