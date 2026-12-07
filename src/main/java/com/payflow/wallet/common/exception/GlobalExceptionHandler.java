package com.payflow.wallet.common.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

/**
 * Central exception handler converting validation, domain, security, and unexpected errors into RFC 7807 ProblemDetail responses.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

	/** Formats Bean Validation (@Valid) field errors as a 400 ProblemDetail with an "errors" field map. */
	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ProblemDetail handleValidationException(MethodArgumentNotValidException ex) {
		Map<String, String> fieldErrors = new HashMap<>();
		ex.getBindingResult().getFieldErrors()
				.forEach(error -> fieldErrors.put(error.getField(), error.getDefaultMessage()));
		ProblemDetail problemDetail = buildProblemDetail(
				HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Input validation failed");
		problemDetail.setProperty("errors", fieldErrors);
		return problemDetail;
	}

	/** Converts any BusinessException (including PayflowException subclasses) using its configured HTTP status and error code. */
	@ExceptionHandler(BusinessException.class)
	public ProblemDetail handleBusinessException(BusinessException ex) {
		return buildProblemDetail(ex.getHttpStatus(), ex.getErrorCode(), ex.getMessage());
	}

	/** Logs and masks unhandled exceptions as a generic 500 ProblemDetail so internal details are not leaked. */
	@ExceptionHandler(Exception.class)
	public ProblemDetail handleException(Exception ex) {
		log.error("Unhandled exception", ex);
		return buildProblemDetail(
				HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Unexpected error occurred");
	}

	/** Builds a consistent ProblemDetail payload with title and UTC timestamp. */
	private ProblemDetail buildProblemDetail(HttpStatus status, String title, String detail) {
		ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(status, detail);
		problemDetail.setTitle(title);
		problemDetail.setProperty("timestamp", Instant.now());
		return problemDetail;
	}

	/** Handles Spring Security authentication failures (401) forwarded via HandlerExceptionResolver. */
	@ExceptionHandler(AuthenticationException.class)
	public ProblemDetail handleAuthenticationException(AuthenticationException ex) {
		return buildProblemDetail(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Authentication failed");
	}

	/** Handles Spring Security authorization failures (403) forwarded via HandlerExceptionResolver. */
	@ExceptionHandler(AccessDeniedException.class)
	public ProblemDetail handleAccessDeniedException(AccessDeniedException ex) {
		return buildProblemDetail(HttpStatus.FORBIDDEN, "FORBIDDEN", "Access denied");
	}
}
