package com.payflow.wallet.wallet.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import com.payflow.wallet.common.exception.BusinessException;
import com.payflow.wallet.common.exception.ConflictException;
import com.payflow.wallet.common.exception.ResourceNotFoundException;
import com.payflow.wallet.wallet.domain.LedgerEntry;
import com.payflow.wallet.wallet.domain.LedgerEntryType;
import com.payflow.wallet.wallet.domain.Wallet;
import com.payflow.wallet.wallet.domain.WalletStatus;
import com.payflow.wallet.wallet.dto.LedgerEntryResponse;
import com.payflow.wallet.wallet.dto.PagedResponse;
import com.payflow.wallet.wallet.dto.WalletResponse;
import com.payflow.wallet.wallet.repository.LedgerEntryRepository;
import com.payflow.wallet.wallet.repository.WalletRepository;

/**
 * Unit tests for WalletService covering provisioning, reads, pagination,
 * pessimistic-locked credit/debit, and error paths without starting Spring.
 */
@ExtendWith(MockitoExtension.class)
class WalletServiceTest {

    @Mock
    private WalletRepository walletRepository;

    @Mock
    private LedgerEntryRepository ledgerEntryRepository;

    @InjectMocks
    private WalletService walletService;

    @Test
    void createWalletForUserCreatesZeroBalanceInrWallet() {
        UUID userId = UUID.randomUUID();
        UUID walletId = UUID.randomUUID();
        when(walletRepository.existsByUserId(userId)).thenReturn(false);
        when(walletRepository.save(any(Wallet.class))).thenAnswer(invocation -> {
            Wallet w = invocation.getArgument(0);
            ReflectionTestUtils.setField(w, "id", walletId);
            return w;
        });

        WalletResponse response = walletService.createWalletForUser(userId);

        assertEquals(walletId, response.id());
        assertEquals(userId, response.userId());
        assertEquals("INR", response.currency());
        assertEquals(0L, response.balance());
        assertEquals(WalletStatus.ACTIVE, response.status());
    }

    @Test
    void createWalletForUserThrowsConflictWhenWalletAlreadyExists() {
        UUID userId = UUID.randomUUID();
        when(walletRepository.existsByUserId(userId)).thenReturn(true);

        assertThrows(ConflictException.class, () -> walletService.createWalletForUser(userId));
        verify(walletRepository, never()).save(any(Wallet.class));
    }

    @Test
    void getWalletByUserIdReturnsWalletResponse() {
        UUID userId = UUID.randomUUID();
        Wallet wallet = walletWithId(UUID.randomUUID(), userId, 2500L);
        when(walletRepository.findByUserId(userId)).thenReturn(Optional.of(wallet));

        WalletResponse response = walletService.getWalletByUserId(userId);

        assertEquals(wallet.getId(), response.id());
        assertEquals(userId, response.userId());
        assertEquals(2500L, response.balance());
        assertEquals("INR", response.currency());
    }

    @Test
    void getWalletByUserIdThrowsNotFoundWhenMissing() {
        UUID userId = UUID.randomUUID();
        when(walletRepository.findByUserId(userId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> walletService.getWalletByUserId(userId));
    }

    @Test
    void getLedgerForUserReturnsPagedLedgerEntries() {
        UUID userId = UUID.randomUUID();
        UUID walletId = UUID.randomUUID();
        UUID txId = UUID.randomUUID();
        Wallet wallet = walletWithId(walletId, userId, 1000L);
        Pageable pageable = PageRequest.of(0, 10);
        LedgerEntry entry = new LedgerEntry(txId, walletId, LedgerEntryType.CREDIT, 1000L, 1000L);
        Page<LedgerEntry> page = new PageImpl<>(List.of(entry), pageable, 1);

        when(walletRepository.findByUserId(userId)).thenReturn(Optional.of(wallet));
        when(ledgerEntryRepository.findByWalletIdOrderByCreatedAtDesc(walletId, pageable)).thenReturn(page);

        PagedResponse<LedgerEntryResponse> response = walletService.getLedgerForUser(userId, pageable);

        assertEquals(1, response.items().size());
        assertEquals(txId, response.items().get(0).transactionId());
        assertEquals(LedgerEntryType.CREDIT, response.items().get(0).entryType());
        assertEquals(1000L, response.items().get(0).amount());
        assertEquals(1000L, response.items().get(0).balanceAfter());
        assertEquals(0, response.page());
        assertEquals(10, response.size());
        assertEquals(1L, response.totalItems());
        assertTrue(response.last());
    }

    @Test
    void getLedgerForUserThrowsNotFoundWhenWalletMissing() {
        UUID userId = UUID.randomUUID();
        when(walletRepository.findByUserId(userId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> walletService.getLedgerForUser(userId, PageRequest.of(0, 10)));
        verify(ledgerEntryRepository, never()).findByWalletIdOrderByCreatedAtDesc(any(), any());
    }

    @Test
    void creditLocksWalletUpdatesBalanceAndSavesLedgerEntry() {
        UUID walletId = UUID.randomUUID();
        UUID txId = UUID.randomUUID();
        Wallet wallet = walletWithId(walletId, UUID.randomUUID(), 500L);

        when(walletRepository.findByIdForUpdate(walletId)).thenReturn(Optional.of(wallet));
        when(walletRepository.save(wallet)).thenReturn(wallet);
        when(ledgerEntryRepository.save(any(LedgerEntry.class))).thenAnswer(inv -> inv.getArgument(0));

        LedgerEntry result = walletService.credit(walletId, txId, 300L);

        assertEquals(800L, wallet.getBalance());
        assertEquals(txId, result.getTransactionId());
        assertEquals(walletId, result.getWalletId());
        assertEquals(LedgerEntryType.CREDIT, result.getEntryType());
        assertEquals(300L, result.getAmount());
        assertEquals(800L, result.getBalanceAfter());
        verify(walletRepository).findByIdForUpdate(walletId);
    }

    @Test
    void creditThrowsNotFoundWhenLockedWalletMissing() {
        UUID walletId = UUID.randomUUID();
        when(walletRepository.findByIdForUpdate(walletId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> walletService.credit(walletId, UUID.randomUUID(), 100L));
        verify(walletRepository, never()).save(any());
        verify(ledgerEntryRepository, never()).save(any());
    }

    @Test
    void debitLocksWalletUpdatesBalanceAndSavesLedgerEntry() {
        UUID walletId = UUID.randomUUID();
        UUID txId = UUID.randomUUID();
        Wallet wallet = walletWithId(walletId, UUID.randomUUID(), 1000L);

        when(walletRepository.findByIdForUpdate(walletId)).thenReturn(Optional.of(wallet));
        when(walletRepository.save(wallet)).thenReturn(wallet);
        when(ledgerEntryRepository.save(any(LedgerEntry.class))).thenAnswer(inv -> inv.getArgument(0));

        walletService.debit(walletId, txId, 400L);

        ArgumentCaptor<LedgerEntry> captor = ArgumentCaptor.forClass(LedgerEntry.class);
        verify(ledgerEntryRepository).save(captor.capture());
        LedgerEntry saved = captor.getValue();

        assertEquals(600L, wallet.getBalance());
        assertEquals(txId, saved.getTransactionId());
        assertEquals(walletId, saved.getWalletId());
        assertEquals(LedgerEntryType.DEBIT, saved.getEntryType());
        assertEquals(400L, saved.getAmount());
        assertEquals(600L, saved.getBalanceAfter());
    }

    @Test
    void debitThrowsNotFoundWhenLockedWalletMissing() {
        UUID walletId = UUID.randomUUID();
        when(walletRepository.findByIdForUpdate(walletId)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> walletService.debit(walletId, UUID.randomUUID(), 100L));
        verify(walletRepository, never()).save(any());
        verify(ledgerEntryRepository, never()).save(any());
    }

    @Test
    void debitWithInsufficientBalanceDoesNotSaveWalletOrLedger() {
        UUID walletId = UUID.randomUUID();
        Wallet wallet = walletWithId(walletId, UUID.randomUUID(), 200L);
        when(walletRepository.findByIdForUpdate(walletId)).thenReturn(Optional.of(wallet));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> walletService.debit(walletId, UUID.randomUUID(), 500L));

        assertEquals("INSUFFICIENT_BALANCE", ex.getErrorCode());
        assertEquals(200L, wallet.getBalance());
        verify(walletRepository, never()).save(any());
        verify(ledgerEntryRepository, never()).save(any());
    }

    private Wallet walletWithId(UUID walletId, UUID userId, long initialBalance) {
        Wallet wallet = new Wallet(userId, "INR");
        ReflectionTestUtils.setField(wallet, "id", walletId);
        if (initialBalance > 0) {
            wallet.credit(initialBalance);
        }
        return wallet;
    }
}
