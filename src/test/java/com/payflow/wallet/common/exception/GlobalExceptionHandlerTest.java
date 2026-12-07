package com.payflow.wallet.common.exception;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerTest {

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.standaloneSetup(new TestController())
				.setControllerAdvice(new GlobalExceptionHandler())
				.build();
	}

	@Test
	void handlesResourceNotFoundAsProblemDetail() throws Exception {
		mockMvc.perform(get("/test/not-found"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.title").value("NOT_FOUND"))
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.detail").value("Wallet not found"))
				.andExpect(jsonPath("$.timestamp").exists());
	}

	@Test
	void handlesConflictAsProblemDetail() throws Exception {
		mockMvc.perform(get("/test/conflict"))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.title").value("CONFLICT"))
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.detail").value("Duplicate idempotency key"))
				.andExpect(jsonPath("$.timestamp").exists());
	}

	@Test
	void handlesPayflowExceptionAsProblemDetail() throws Exception {
		mockMvc.perform(get("/test/payflow"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.title").value("INVALID_AMOUNT"))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.detail").value("Amount must be positive"))
				.andExpect(jsonPath("$.timestamp").exists());
	}

	@Test
	void handlesBusinessExceptionAsProblemDetail() throws Exception {
		mockMvc.perform(get("/test/business"))
				.andExpect(status().isTooManyRequests())
				.andExpect(jsonPath("$.title").value("RATE_LIMIT_EXCEEDED"))
				.andExpect(jsonPath("$.status").value(429))
				.andExpect(jsonPath("$.detail").value("Too many requests"))
				.andExpect(jsonPath("$.timestamp").exists());
	}

	@Test
	void handlesValidationExceptionAsProblemDetail() throws Exception {
		mockMvc.perform(post("/test/validate")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"name\":\"\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.title").value("VALIDATION_FAILED"))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.detail").value("Input validation failed"))
				.andExpect(jsonPath("$.errors.name").exists())
				.andExpect(jsonPath("$.timestamp").exists());
	}

	@Test
	void handlesUnexpectedExceptionAsProblemDetail() throws Exception {
		mockMvc.perform(get("/test/unexpected"))
				.andExpect(status().isInternalServerError())
				.andExpect(jsonPath("$.title").value("INTERNAL_ERROR"))
				.andExpect(jsonPath("$.status").value(500))
				.andExpect(jsonPath("$.detail").value("Unexpected error occurred"))
				.andExpect(jsonPath("$.timestamp").exists());
	}

	@Test
	void handlesAuthenticationExceptionAsProblemDetail() throws Exception {
		mockMvc.perform(get("/test/unauthenticated"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.title").value("UNAUTHORIZED"))
				.andExpect(jsonPath("$.status").value(401))
				.andExpect(jsonPath("$.detail").value("Authentication failed"))
				.andExpect(jsonPath("$.timestamp").exists());
	}

	@Test
	void handlesAccessDeniedExceptionAsProblemDetail() throws Exception {
		mockMvc.perform(get("/test/forbidden"))
				.andExpect(status().isForbidden())
				.andExpect(jsonPath("$.title").value("FORBIDDEN"))
				.andExpect(jsonPath("$.status").value(403))
				.andExpect(jsonPath("$.detail").value("Access denied"))
				.andExpect(jsonPath("$.timestamp").exists());
	}

	@RestController
	static class TestController {

		@GetMapping("/test/not-found")
		void notFound() {
			throw new ResourceNotFoundException("Wallet not found");
		}

		@GetMapping("/test/conflict")
		void conflict() {
			throw new ConflictException("Duplicate idempotency key");
		}

		@GetMapping("/test/payflow")
		void payflow() {
			throw new PayflowException("INVALID_AMOUNT", "Amount must be positive");
		}

		@GetMapping("/test/business")
		void business() {
			throw new BusinessException("Too many requests", HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMIT_EXCEEDED");
		}

		@PostMapping("/test/validate")
		void validate(@Valid @RequestBody SampleRequest request) {
		}

		@GetMapping("/test/unexpected")
		void unexpected() {
			throw new IllegalStateException("boom");
		}

		@GetMapping("/test/unauthenticated")
		void unauthenticated() {
			throw new BadCredentialsException("Bad credentials");
		}

		@GetMapping("/test/forbidden")
		void forbidden() {
			throw new AccessDeniedException("Forbidden");
		}
	}

	record SampleRequest(@NotBlank String name) {
	}
}
