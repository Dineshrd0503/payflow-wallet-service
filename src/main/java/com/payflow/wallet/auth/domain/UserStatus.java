package com.payflow.wallet.auth.domain;

/**
 * Lifecycle status of a user account; only ACTIVE accounts can authenticate.
 */
public enum UserStatus {
    ACTIVE,
    SUSPENDED
}
