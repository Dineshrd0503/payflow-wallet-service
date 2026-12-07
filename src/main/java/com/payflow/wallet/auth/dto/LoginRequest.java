package com.payflow.wallet.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * Request payload for authenticating an existing user with email and password.
 */
public record LoginRequest(@NotBlank @Email String email,
    @NotBlank String password
) {

    /** Redacts the plaintext password when the record is converted to a string or logged. */
    @Override
    public String toString() {
        return "LoginRequest[email=" + email + ", password=[REDACTED]]";
    }
}
