package com.payflow.wallet.wallet.domain;

/**
 * Lifecycle status of a customer wallet; funds can only move when the wallet is ACTIVE.
 */
public enum WalletStatus {
    ACTIVE,
    FROZEN,
    CLOSED
    
}
