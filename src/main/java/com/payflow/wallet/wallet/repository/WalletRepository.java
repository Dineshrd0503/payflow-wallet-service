package com.payflow.wallet.wallet.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.payflow.wallet.wallet.domain.Wallet;

import jakarta.persistence.LockModeType;

/**
 * Spring Data JPA repository for querying and locking customer wallets.
 */
public interface WalletRepository extends JpaRepository<Wallet, UUID> {

    /** Finds a user's wallet using the idx_wallets_user_id index. */
    Optional<Wallet> findByUserId(UUID userId);

    /** Checks whether a wallet already exists for the given user. */
    boolean existsByUserId(UUID userId);

    /** Acquires a row-level pessimistic write lock (SELECT ... FOR UPDATE) on a single wallet. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT w FROM Wallet w WHERE w.id=:id")
    Optional<Wallet> findByIdForUpdate(@Param("id") UUID id);

    /**
     * Locks multiple wallets in deterministic ascending UUID order (SELECT ... FOR UPDATE)
     * to prevent deadlocks during concurrent bidirectional P2P transfers.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT w FROM Wallet w WHERE w.id IN :ids ORDER BY w.id ASC")
    List<Wallet> findAllByIdInOrderByIdAsc(@Param("ids") List<UUID> ids);

    

}
