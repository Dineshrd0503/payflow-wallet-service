package com.payflow.wallet.auth.service;

import com.payflow.wallet.auth.domain.User;
import com.payflow.wallet.auth.domain.UserStatus;
import com.payflow.wallet.auth.dto.AuthResponse;
import com.payflow.wallet.auth.dto.LoginRequest;
import com.payflow.wallet.auth.dto.RefreshTokenRequest;
import com.payflow.wallet.auth.dto.RegisterRequest;
import com.payflow.wallet.auth.dto.SetPinRequest;
import com.payflow.wallet.auth.dto.UserprofileResponse;
import com.payflow.wallet.auth.repository.UserRepository;
import com.payflow.wallet.auth.security.JwtProperties;
import com.payflow.wallet.auth.security.JwtService;
import com.payflow.wallet.auth.security.UserPrincipal;
import com.payflow.wallet.common.exception.BusinessException;
import com.payflow.wallet.common.exception.ConflictException;
import com.payflow.wallet.common.exception.ResourceNotFoundException;
import com.payflow.wallet.wallet.service.WalletService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Pure Mockito unit tests for AuthService business logic without starting a Spring context.
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

	@Mock
	private UserRepository userRepository;
	@Mock
	private AuthenticationManager authenticationManager;
	@Mock
	private WalletService walletService;

	private PasswordEncoder passwordEncoder;
	private JwtService jwtService;
	private AuthService authService;

	@BeforeEach
	void setUp() {
		passwordEncoder = new BCryptPasswordEncoder();
		JwtProperties properties = new JwtProperties(
				"dGhpcy1pcy1hLXRlc3Qtb25seS0yNTYtYml0LXNlY3JldC1rZXktZm9yLXBheWZsb3c=",
				900_000L,
				604_800_000L
		);
		jwtService = new JwtService(properties);
		authService = new AuthService(userRepository, passwordEncoder, jwtService, properties, authenticationManager,walletService);
	}

	@Test
	void registerNormalizesEmailAndHashesPassword() {
		when(userRepository.existsByEmailIgnoreCase("alice@example.com")).thenReturn(false);
		when(userRepository.save(any(User.class))).thenAnswer(inv -> {
			User saved = inv.getArgument(0);
			saved.setId(UUID.randomUUID());
			return saved;
		});

		AuthResponse response = authService.register(new RegisterRequest("  Alice@Example.com ", " Alice ", "secret123"));

		ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
		verify(userRepository).save(userCaptor.capture());
		User persisted = userCaptor.getValue();
		assertEquals("alice@example.com", persisted.getEmail());
		assertEquals("Alice", persisted.getFullName());
		assertNotEquals("secret123", persisted.getPasswordHash());
		assertTrue(passwordEncoder.matches("secret123", persisted.getPasswordHash()));
		verify(walletService).createWalletForUser(persisted.getId());

		assertEquals("alice@example.com", response.user().email());
		assertEquals("Alice", response.user().fullname());
		assertEquals("Bearer", response.tokenType());
		assertEquals(900L, response.expiresInSeconds());
	}

	@Test
	void registerRejectsDuplicateEmail() {
		when(userRepository.existsByEmailIgnoreCase("alice@example.com")).thenReturn(true);

		assertThrows(ConflictException.class,
				() -> authService.register(new RegisterRequest("alice@example.com", "Alice", "secret123")));
		verifyNoInteractions(walletService);
	}

	@Test
	void loginAuthenticatesAndIssuesTokens() {
		User user = new User("alice@example.com", "Alice", "hashed-pw");
		user.setId(UUID.randomUUID());
		UserPrincipal principal = UserPrincipal.from(user);

		when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
				.thenReturn(new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
		when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));

		AuthResponse response = authService.login(new LoginRequest("  Alice@Example.com ", "secret123"));

		ArgumentCaptor<UsernamePasswordAuthenticationToken> authCaptor =
				ArgumentCaptor.forClass(UsernamePasswordAuthenticationToken.class);
		verify(authenticationManager).authenticate(authCaptor.capture());
		assertEquals("alice@example.com", authCaptor.getValue().getPrincipal());
		assertEquals("secret123", authCaptor.getValue().getCredentials());

		assertEquals("alice@example.com", response.user().email());
		assertTrue(jwtService.isAccessToken(jwtService.parseClaims(response.accessToken())));
		assertTrue(jwtService.isRefreshToken(jwtService.parseClaims(response.refreshToken())));
	}

	@Test
	void refreshRejectsAccessToken() {
		User user = new User("alice@example.com", "Alice", "hashed");
		user.setId(UUID.randomUUID());
		String accessToken = jwtService.generateAccessToken(UserPrincipal.from(user));

		BusinessException ex = assertThrows(BusinessException.class,
				() -> authService.refresh(new RefreshTokenRequest(accessToken)));
		assertEquals(HttpStatus.UNAUTHORIZED, ex.getHttpStatus());
	}

	@Test
	void refreshRejectsInvalidToken() {
		BusinessException ex = assertThrows(BusinessException.class,
				() -> authService.refresh(new RefreshTokenRequest("not.a.jwt")));
		assertEquals(HttpStatus.UNAUTHORIZED, ex.getHttpStatus());
	}

	@Test
	void refreshRejectsSuspendedUser() {
		User user = new User("alice@example.com", "Alice", "hashed");
		user.setId(UUID.randomUUID());
		user.setStatus(UserStatus.SUSPENDED);
		String refreshToken = jwtService.generateRefreshToken(UserPrincipal.from(user));

		when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));

		BusinessException ex = assertThrows(BusinessException.class,
				() -> authService.refresh(new RefreshTokenRequest(refreshToken)));
		assertEquals(HttpStatus.FORBIDDEN, ex.getHttpStatus());
	}

	@Test
	void getProfileReturnsSafeSummary() {
		UUID userId = UUID.randomUUID();
		User user = new User("alice@example.com", "Alice", "hashed");
		user.setId(userId);
		when(userRepository.findById(userId)).thenReturn(Optional.of(user));

		UserprofileResponse profile = authService.getProfile(userId);

		assertEquals(userId, profile.uuid());
		assertEquals("alice@example.com", profile.email());
		assertFalse(profile.pinConfigured());
	}

	@Test
	void getProfileThrowsWhenUserMissing() {
		UUID missingId = UUID.randomUUID();
		when(userRepository.findById(missingId)).thenReturn(Optional.empty());

		assertThrows(ResourceNotFoundException.class, () -> authService.getProfile(missingId));
	}

	@Test
	void setPinStoresBcryptHash() {
		UUID userId = UUID.randomUUID();
		User user = new User("alice@example.com", "Alice", "hashed");
		user.setId(userId);
		when(userRepository.findById(userId)).thenReturn(Optional.of(user));

		authService.setPin(userId, new SetPinRequest("1234"));

		assertNotEquals("1234", user.getPinHash());
		assertTrue(passwordEncoder.matches("1234", user.getPinHash()));
		verify(userRepository).save(user);
	}

	@Test
	void refreshThrowsWhenUserMissing() {
		User user = new User("alice@example.com", "Alice", "hashed");
		user.setId(UUID.randomUUID());
		String refreshToken = jwtService.generateRefreshToken(UserPrincipal.from(user));

		when(userRepository.findById(user.getId())).thenReturn(Optional.empty());

		assertThrows(ResourceNotFoundException.class,
				() -> authService.refresh(new RefreshTokenRequest(refreshToken)));
	}

	@Test
	void setPinThrowsWhenUserMissing() {
		UUID missingId = UUID.randomUUID();
		when(userRepository.findById(missingId)).thenReturn(Optional.empty());

		assertThrows(ResourceNotFoundException.class,
				() -> authService.setPin(missingId, new SetPinRequest("1234")));
	}
}
