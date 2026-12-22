package com.payflow.wallet.auth.security;

import java.util.Date;
import java.time.Instant;
import java.util.UUID;

import javax.crypto.SecretKey;

import org.springframework.stereotype.Service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

/**
 * Issues and cryptographically verifies HMAC-SHA256 access and refresh JWTs using JwtProperties.
 */
@Service 
public class JwtService {

    public static final String TOKEN_TYPE_CLAIM="type";
    public static final String ACCESS_TOKEN_TYPE="ACCESS";
    public static final String REFRESH_TOKEN_TYPE="REFRESH";

    private final JwtProperties jwtProperties;

    private final SecretKey signingKey;

    public JwtService(JwtProperties jwtProperties){
        this.jwtProperties=jwtProperties;
        this.signingKey=Keys.hmacShaKeyFor(Decoders.BASE64.decode(jwtProperties.secret()));
    }

    /** Generates a short-lived ACCESS token used to authenticate API requests. */
    public String generateAccessToken(UserPrincipal principal){
        return buildToken(principal,ACCESS_TOKEN_TYPE,jwtProperties.accessTokenExpirationMs());
    }

    /** Generates a long-lived REFRESH token used solely to obtain new access tokens. */
    public String generateRefreshToken(UserPrincipal principal){
        return buildToken(principal, REFRESH_TOKEN_TYPE, jwtProperties.refreshTokenExpirationMs());
    }

    /** Verifies the JWT signature and expiration, returning the decoded Claims payload. */
    public Claims parseClaims(String token){
        return Jwts.parser().verifyWith(signingKey)
        .build().parseSignedClaims(token)
        .getPayload();
    }

    /** Returns true only if the token's "type" claim is ACCESS. */
    public boolean isAccessToken(Claims claims){
        return ACCESS_TOKEN_TYPE.equals(
            claims.get(TOKEN_TYPE_CLAIM,String.class)
        );
    }

    /** Returns true only if the token's "type" claim is REFRESH. */
    public boolean isRefreshToken(Claims claims){
        return REFRESH_TOKEN_TYPE.equals(
            claims.get(TOKEN_TYPE_CLAIM,String.class)
        );
    }

    /** Extracts the user's email address from verified JWT claims. */
    public String extractEmail(Claims claims){
        return claims.get("email",String.class);
    }

    /** Extracts the user's UUID from the JWT "sub" (subject) claim. */
    public UUID extractUserId(Claims claims){
        return UUID.fromString(claims.getSubject());
    }

    /** Builds and signs a JWT with unique jti, subject user ID, email, role, token type, and expiration. */
    private String buildToken(UserPrincipal principal, String tokenType, long expirationMs) {
		Instant now = Instant.now();
		return Jwts.builder()
				.id(UUID.randomUUID().toString())
				.subject(principal.getId().toString())
				.claim("email", principal.getEmail())
				.claim("role", principal.getRole().name())
				.claim(TOKEN_TYPE_CLAIM, tokenType)
				.issuedAt(Date.from(now))
				.expiration(Date.from(now.plusMillis(expirationMs)))
				.signWith(signingKey)
				.compact();
	}



}
