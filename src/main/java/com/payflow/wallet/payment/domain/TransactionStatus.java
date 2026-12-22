package com.payflow.wallet.payment.domain;

/**
 * Lifecycle state of a transaction (PENDING transitions once to COMPLETED or FAILED).
 */
public enum TransactionStatus {
    PENDING,
    COMPLETED,
    FAILED

}
