package com.payflow.wallet.wallet.service;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.payflow.wallet.common.exception.ConflictException;
import com.payflow.wallet.common.exception.ResourceNotFoundException;
import com.payflow.wallet.wallet.dto.LedgerEntryResponse;
import com.payflow.wallet.wallet.dto.PagedResponse;
import com.payflow.wallet.wallet.dto.WalletResponse;
import com.payflow.wallet.wallet.repository.LedgerEntryRepository;
import com.payflow.wallet.wallet.repository.WalletRepository;
import com.payflow.wallet.wallet.domain.LedgerEntry;
import com.payflow.wallet.wallet.domain.LedgerEntryType;
import com.payflow.wallet.wallet.domain.Wallet;

import lombok.RequiredArgsConstructor;

/**
 * Manages wallet provisioning, balance/ledger reads, and atomic ledger-backed debits and credits.
 */
@Service
@RequiredArgsConstructor
public class WalletService {
    private static final String DEFAULT_CURRENCY="INR";
    private final WalletRepository walletRepository;
    private final LedgerEntryRepository ledgerEntryRepository;

    /** Provisions a new INR wallet with zero balance for a newly registered user. */
    @Transactional
    public WalletResponse createWalletForUser(UUID userId){
        if(walletRepository.existsByUserId(userId))
            throw new ConflictException("Wallet already exists for user");
        Wallet saved=walletRepository.save(new Wallet(userId,DEFAULT_CURRENCY));
        return WalletResponse.from(saved);
    }

    /** Returns the wallet owned by the given user ID. */
    @Transactional(readOnly=true)
    public WalletResponse getWalletByUserId(UUID userId){
        return WalletResponse.from(findWalletByUserIdOrThrow(userId));
    }

    /** Returns paginated ledger history (newest first) for the given user's wallet. */
    @Transactional(readOnly=true)
    public PagedResponse<LedgerEntryResponse> getLedgerForUser(UUID userId,Pageable pageable){
        Wallet wallet=findWalletByUserIdOrThrow(userId);
        Page<LedgerEntryResponse> page=ledgerEntryRepository
                .findByWalletIdOrderByCreatedAtDesc(wallet.getId(), pageable)
                .map(LedgerEntryResponse::from);
        return PagedResponse.from(page);
    }

    /** Locks a wallet by ID, credits it, and appends a CREDIT ledger entry. */
    @Transactional
    public LedgerEntry credit(UUID walletId,UUID transactionId,long amount){
        Wallet wallet=findWalletForUpdateOrThrow(walletId);
        return credit(wallet, transactionId, amount);
    }

    /** Credits an already-locked wallet and appends a CREDIT ledger entry. */
    @Transactional
	public LedgerEntry credit(Wallet wallet, UUID transactionId, long amount) {
		long newBalance = wallet.credit(amount);
		return saveBalanceAndLedger(wallet, transactionId, LedgerEntryType.CREDIT, amount, newBalance);
	}

    /** Locks a wallet by ID, debits it, and appends a DEBIT ledger entry. */
    @Transactional
    public LedgerEntry debit(UUID walletId,UUID transactionId,long amount){
        Wallet wallet=findWalletForUpdateOrThrow(walletId);
        return debit(wallet, transactionId, amount);
    }

    /** Debits an already-locked wallet and appends a DEBIT ledger entry. */
    @Transactional
    public LedgerEntry debit(Wallet wallet,UUID transactionId,long amount){
        long newBalance = wallet.debit(amount);
		return saveBalanceAndLedger(wallet, transactionId, LedgerEntryType.DEBIT, amount, newBalance);
    }

    /** Looks up a user's wallet or throws ResourceNotFoundException. */
    private Wallet findWalletByUserIdOrThrow(UUID userId){
        return walletRepository.findByUserId(userId)
        .orElseThrow(()->new ResourceNotFoundException("Wallet Not Found"));
    }

    /** Acquires a pessimistic write lock on a wallet or throws ResourceNotFoundException. */
    private Wallet findWalletForUpdateOrThrow(UUID walletId){
        return walletRepository.findByIdForUpdate(walletId)
        .orElseThrow(()->new ResourceNotFoundException("Wallet Not Found"));
    }

    /** Persists the updated wallet balance alongside its immutable ledger entry. */
    	private LedgerEntry saveBalanceAndLedger(
			Wallet wallet,
			UUID transactionId,
			LedgerEntryType entryType,
			long amount,
			long balanceAfter
	) {
		walletRepository.save(wallet);
		return ledgerEntryRepository.save(
				new LedgerEntry(transactionId, wallet.getId(), entryType, amount, balanceAfter)
		);
	}

    
}
