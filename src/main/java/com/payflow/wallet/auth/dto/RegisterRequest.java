package com.payflow.wallet.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request payload for onboarding a new Payflow user account with email, full name, and password.
 */
public record RegisterRequest(@NotBlank @Email @Size(max=255) String email,
@NotBlank @Size(min=2,max=150) String fullName,
@NotBlank @Size(min=8, max=72) String password) {

    /** Redacts the plaintext password when the record is converted to a string or logged. */
    @Override
    public String toString() {
        return "RegisterRequest[email=" + email + ", fullName=" + fullName + ", password=[REDACTED]]";
    }
}
