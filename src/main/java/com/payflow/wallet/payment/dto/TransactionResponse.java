package com.payflow.wallet.payment.dto;
import java.time.Instant;
import java.util.UUID;

import com.payflow.wallet.payment.domain.Transaction;
import com.payflow.wallet.payment.domain.TransactionStatus;
import com.payflow.wallet.payment.domain.TransactionType;

/**
 * Public summary of a payment transaction returned by payment endpoints.
 */

public record TransactionResponse(
    UUID id, String idempotencyKey,
    TransactionType type, TransactionStatus status,
    long amount, String currency,
    UUID sourceWalletId,UUID targetWalletId,
    String description, Instant createdAt
) {

    public static TransactionResponse from(Transaction tx){
        return new TransactionResponse(tx.getId(), tx.getIdempotencyKey(), 
        tx.getType(), tx.getStatus(), tx.getAmount(), tx.getCurrency(),
         tx.getSourceWalletId(),
                tx.getTargetWalletId(),
                tx.getDescription(),
                tx.getCreatedAt());
    }
    
}
