package com.payflow.wallet.auth.controller;

import com.jayway.jsonpath.JsonPath;
import com.payflow.wallet.TestcontainersConfiguration;
import com.payflow.wallet.auth.domain.User;
import com.payflow.wallet.auth.domain.UserStatus;
import com.payflow.wallet.auth.repository.UserRepository;
import com.payflow.wallet.auth.security.JwtProperties;
import com.payflow.wallet.auth.security.JwtService;
import com.payflow.wallet.auth.security.UserPrincipal;
import com.payflow.wallet.wallet.repository.WalletRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end integration tests for AuthController, Spring Security JWT filter chain,
 * GlobalExceptionHandler ProblemDetail responses, and PostgreSQL persistence via Testcontainers.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class AuthControllerIntegrationTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private WalletRepository walletRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private JwtProperties jwtProperties;

	@BeforeEach
	void cleanUp() {
		walletRepository.deleteAll();
		userRepository.deleteAll();
	}

	@Test
	void validatesPayloadsAcrossAuthEndpoints() throws Exception {
		mockMvc.perform(post("/api/v1/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"not-an-email","fullName":"","password":"short"}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.title").value("VALIDATION_FAILED"))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.errors.email").exists())
				.andExpect(jsonPath("$.errors.fullName").exists())
				.andExpect(jsonPath("$.errors.password").exists());

		mockMvc.perform(post("/api/v1/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"bad-email","password":""}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.title").value("VALIDATION_FAILED"))
				.andExpect(jsonPath("$.errors.email").exists())
				.andExpect(jsonPath("$.errors.password").exists());

		mockMvc.perform(post("/api/v1/auth/refresh")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"refreshToken":""}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.title").value("VALIDATION_FAILED"))
				.andExpect(jsonPath("$.errors.refreshToken").exists());
	}

	@Test
	void fullAuthFlowAndFailurePathsWorkEndToEnd() throws Exception {
		String registerBody = """
				{
				  "email": "alice@payflow.test",
				  "fullName": "Alice",
				  "password": "StrongPassword123"
				}
				""";

		mockMvc.perform(post("/api/v1/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content(registerBody))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.accessToken").isNotEmpty())
				.andExpect(jsonPath("$.refreshToken").isNotEmpty())
				.andExpect(jsonPath("$.user.email").value("alice@payflow.test"))
				.andExpect(jsonPath("$.user.fullname").value("Alice"))
				.andExpect(jsonPath("$.user.pinConfigured").value(false));

		// Verify password is stored hashed in PostgreSQL and a wallet was automatically created
		User persistedUser = userRepository.findByEmailIgnoreCase("alice@payflow.test").orElseThrow();
		assertNotEquals("StrongPassword123", persistedUser.getPasswordHash());
		assertTrue(passwordEncoder.matches("StrongPassword123", persistedUser.getPasswordHash()));
		assertTrue(walletRepository.existsByUserId(persistedUser.getId()));

		// Case-insensitive duplicate registration -> 409 ProblemDetail
		mockMvc.perform(post("/api/v1/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"ALICE@PAYFLOW.TEST","fullName":"Alice","password":"StrongPassword123"}
								"""))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.title").value("CONFLICT"))
				.andExpect(jsonPath("$.status").value(409));

		// Wrong password -> 401 ProblemDetail
		mockMvc.perform(post("/api/v1/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"alice@payflow.test","password":"wrong"}
								"""))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.title").value("UNAUTHORIZED"));

		// Case-insensitive login -> 200 OK
		MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"ALICE@PAYFLOW.TEST","password":"StrongPassword123"}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.accessToken").isNotEmpty())
				.andExpect(jsonPath("$.refreshToken").isNotEmpty())
				.andReturn();

		String accessToken = JsonPath.read(loginResult.getResponse().getContentAsString(), "$.accessToken");
		String refreshToken = JsonPath.read(loginResult.getResponse().getContentAsString(), "$.refreshToken");

		// Protected /me rejects missing, malformed, expired, and REFRESH tokens -> 401 ProblemDetail
		mockMvc.perform(get("/api/v1/auth/me"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.title").value("UNAUTHORIZED"));

		mockMvc.perform(get("/api/v1/auth/me")
						.header("Authorization", "Bearer not.a.valid.jwt"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.title").value("UNAUTHORIZED"));

		JwtService expiredJwtService = new JwtService(new JwtProperties(jwtProperties.secret(), -1_000L, -1_000L));
		String expiredToken = expiredJwtService.generateAccessToken(UserPrincipal.from(persistedUser));
		mockMvc.perform(get("/api/v1/auth/me")
						.header("Authorization", "Bearer " + expiredToken))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.title").value("UNAUTHORIZED"));

		mockMvc.perform(get("/api/v1/auth/me")
						.header("Authorization", "Bearer " + refreshToken))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.title").value("UNAUTHORIZED"));

		// Invalid PIN formats -> 400 ProblemDetail
		for (String invalidPin : new String[]{"12", "abcd", "1234567"}) {
			mockMvc.perform(put("/api/v1/auth/pin")
							.header("Authorization", "Bearer " + accessToken)
							.contentType(MediaType.APPLICATION_JSON)
							.content("{\"pin\":\"" + invalidPin + "\"}"))
					.andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.title").value("VALIDATION_FAILED"))
					.andExpect(jsonPath("$.errors.pin").exists());
		}

		// Set valid PIN -> 204 No Content and verify BCrypt hash in DB
		mockMvc.perform(put("/api/v1/auth/pin")
						.header("Authorization", "Bearer " + accessToken)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"pin":"1234"}
								"""))
				.andExpect(status().isNoContent());

		User updatedUser = userRepository.findByEmailIgnoreCase("alice@payflow.test").orElseThrow();
		assertNotEquals("1234", updatedUser.getPinHash());
		assertTrue(passwordEncoder.matches("1234", updatedUser.getPinHash()));

		// Protected /me with ACCESS token now shows pinConfigured=true
		mockMvc.perform(get("/api/v1/auth/me")
						.header("Authorization", "Bearer " + accessToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.pinConfigured").value(true));

		// Refresh rejects ACCESS token and returns a working ACCESS token when given REFRESH token
		mockMvc.perform(post("/api/v1/auth/refresh")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"refreshToken\":\"" + accessToken + "\"}"))
				.andExpect(status().isUnauthorized());

		MvcResult refreshResult = mockMvc.perform(post("/api/v1/auth/refresh")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"refreshToken\":\"" + refreshToken + "\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.accessToken").isNotEmpty())
				.andExpect(jsonPath("$.refreshToken").isNotEmpty())
				.andReturn();

		String rotatedAccessToken = JsonPath.read(refreshResult.getResponse().getContentAsString(), "$.accessToken");
		mockMvc.perform(get("/api/v1/auth/me")
						.header("Authorization", "Bearer " + rotatedAccessToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value("alice@payflow.test"));

		// Suspended user is blocked everywhere: /me (401), /login (401), /refresh (403)
		updatedUser.setStatus(UserStatus.SUSPENDED);
		userRepository.save(updatedUser);

		mockMvc.perform(get("/api/v1/auth/me")
						.header("Authorization", "Bearer " + rotatedAccessToken))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.title").value("UNAUTHORIZED"));

		mockMvc.perform(post("/api/v1/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"alice@payflow.test","password":"StrongPassword123"}
								"""))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.title").value("UNAUTHORIZED"));

		mockMvc.perform(post("/api/v1/auth/refresh")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"refreshToken\":\"" + refreshToken + "\"}"))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.title").value("ACCOUNT_SUSPENDED"));
	}
}
