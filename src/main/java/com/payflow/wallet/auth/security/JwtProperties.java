package com.payflow.wallet.auth.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

/**
 * Immutable configuration properties bound from "payflow.jwt.*" for signing and expiring JWTs.
 */
@Validated 
@ConfigurationProperties(prefix="payflow.jwt")
public record JwtProperties(@NotBlank String secret, @Positive long accessTokenExpirationMs, @Positive long refreshTokenExpirationMs) {

    @Override
    public String toString() {
        return "JwtProperties[secret=[REDACTED], accessTokenExpirationMs=" + accessTokenExpirationMs
                + ", refreshTokenExpirationMs=" + refreshTokenExpirationMs + "]";
    }
}
    

