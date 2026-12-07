package com.payflow.wallet.auth.dto;
import jakarta.validation.constraints.NotBlank;


/**
 * Request payload for exchanging a valid refresh JWT for a fresh pair of access and refresh tokens.
 */
public record RefreshTokenRequest(@NotBlank String refreshToken) {

    /** Redacts the refresh token when the record is converted to a string or logged. */
    @Override
    public String toString() {
        return "RefreshTokenRequest[refreshToken=[REDACTED]]";
    }
}
