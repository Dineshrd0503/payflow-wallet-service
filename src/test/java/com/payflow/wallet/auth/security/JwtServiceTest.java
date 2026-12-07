package com.payflow.wallet.auth.security;

import com.payflow.wallet.auth.domain.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for JwtService token generation, claim extraction, and signature/expiry validation.
 */
class JwtServiceTest {

	private static final String TEST_SECRET =
			"dGhpcy1pcy1hLXRlc3Qtb25seS0yNTYtYml0LXNlY3JldC1rZXktZm9yLXBheWZsb3c=";

	private JwtService jwtService;
	private UserPrincipal principal;

	@BeforeEach
	void setUp() {
		JwtProperties properties = new JwtProperties(TEST_SECRET, 900_000L, 604_800_000L);
		jwtService = new JwtService(properties);

		User user = new User("alice@example.com", "Alice", "hashed-pw");
		user.setId(UUID.randomUUID());
		principal = UserPrincipal.from(user);
	}

	@Test
	void generatesAndParsesAccessToken() {
		String token = jwtService.generateAccessToken(principal);
		Claims claims = jwtService.parseClaims(token);

		assertTrue(jwtService.isAccessToken(claims));
		assertFalse(jwtService.isRefreshToken(claims));
		assertEquals(principal.getId(), jwtService.extractUserId(claims));
		assertEquals("alice@example.com", jwtService.extractEmail(claims));
	}

	@Test
	void generatesAndParsesRefreshToken() {
		String token = jwtService.generateRefreshToken(principal);
		Claims claims = jwtService.parseClaims(token);

		assertTrue(jwtService.isRefreshToken(claims));
		assertFalse(jwtService.isAccessToken(claims));
		assertEquals(principal.getId(), jwtService.extractUserId(claims));
	}

	@Test
	void rejectsTamperedToken() {
		String token = jwtService.generateAccessToken(principal) + "tampered";
		assertThrows(JwtException.class, () -> jwtService.parseClaims(token));
	}

	@Test
	void rejectsExpiredToken() {
		JwtService expiredJwtService = new JwtService(new JwtProperties(TEST_SECRET, -1_000L, -1_000L));
		String expiredToken = expiredJwtService.generateAccessToken(principal);

		assertThrows(ExpiredJwtException.class, () -> jwtService.parseClaims(expiredToken));
	}

	@Test
	void rejectsTokenSignedWithDifferentSecret() {
		String otherSecret = "YW5vdGhlci1kaWZmZXJlbnQtMjU2LWJpdC1zZWNyZXQta2V5LWZvci10ZXN0aW5n";
		JwtService otherJwtService = new JwtService(new JwtProperties(otherSecret, 900_000L, 604_800_000L));
		String foreignToken = otherJwtService.generateAccessToken(principal);

		assertThrows(JwtException.class, () -> jwtService.parseClaims(foreignToken));
	}

	@Test
	void rejectsNullOrBlankToken() {
		assertThrows(IllegalArgumentException.class, () -> jwtService.parseClaims(null));
		assertThrows(IllegalArgumentException.class, () -> jwtService.parseClaims("   "));
	}
}
