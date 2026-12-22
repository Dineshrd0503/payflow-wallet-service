package com.payflow.wallet.wallet.dto;

import java.time.Instant;
import java.util.UUID;

import com.payflow.wallet.wallet.domain.Wallet;
import com.payflow.wallet.wallet.domain.WalletStatus;

/**
 * Public summary of a customer wallet (balance is in minor units, e.g., paise).
 */
public record WalletResponse(UUID id, UUID userId, String currency, long balance, WalletStatus status,
        Instant createdAt, Instant updatedAt) {
    /** Maps a persisted Wallet entity into a WalletResponse DTO. */
    public static WalletResponse from(Wallet wallet) {
        return new WalletResponse(wallet.getId(), wallet.getUserId(), wallet.getCurrency(), wallet.getBalance(),
                wallet.getStatus(), wallet.getCreatedAt(), wallet.getUpdatedAt());
    }

}
