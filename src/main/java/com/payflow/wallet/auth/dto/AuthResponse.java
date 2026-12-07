package com.payflow.wallet.auth.dto;

/**
 * Authentication response returned after registration, login, or token refresh,
 * containing JWT tokens, token expiration, and the user's profile summary.
 */
public record AuthResponse(String accessToken,String refreshToken,
    String tokenType,long expiresInSeconds,
    UserprofileResponse user
) {

    /** Redacts access and refresh tokens when the record is converted to a string or logged. */
    @Override
    public String toString() {
        return "AuthResponse[accessToken=[REDACTED], refreshToken=[REDACTED], tokenType="
                + tokenType + ", expiresInSeconds=" + expiresInSeconds + ", user=" + user + "]";
    }
}
