package com.payflow.wallet.payment.repository;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.payflow.wallet.payment.domain.Transaction;

/**
 * Spring Data JPA repository for idempotency lookups and transaction history queries.
 */
public interface TransactionRepository extends JpaRepository<Transaction, UUID> {

    /** Finds a transaction by its unique idempotency key for safe request replay. */
    Optional<Transaction> findByIdempotencyKey(String idempotencyKey);

    /** Checks whether a transaction with the given idempotency key already exists. */
    boolean existsByIdempotencyKey(String idempotencyKey);

    /**
     * Returns paginated transactions where the wallet is either sender
     * or receiver, newest first.
     */
    @Query("""
                    SELECT t FROM Transaction t
                WHERE t.sourceWalletId=:walletId OR t.targetWalletId=:walletId
                ORDER BY t.createdAt DESC
            """)
    Page<Transaction> findByWalletIdOrderByCreatedAtDesc(@Param("walletId") UUID walletId, Pageable pageable);

     /** Finds a single transaction only if it belongs 
      * to the given wallet (prevents IDOR reads). */

     @Query("""
             SELECT t FROM Transaction t
             WHERE t.id=:transactionId
             AND
             (t.sourceWalletId=:walletId OR t.targetWalletId=:walletId)
             """)
    Optional<Transaction> findByIdAndWalletId(@Param("transactionId") UUID transactionId,@Param("walletId") UUID walletId);


}
