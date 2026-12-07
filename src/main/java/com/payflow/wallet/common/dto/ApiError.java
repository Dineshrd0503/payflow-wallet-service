package com.payflow.wallet.common.dto;

import java.time.Instant;
import java.util.List;

/**
 * Structured error payload containing an error code, message, field violations, and timestamp.
 */
public record ApiError(String code, String message, List<FieldViolation> violations, Instant timestamp) {

	public ApiError(String code, String message) {
		this(code, message, List.of(), Instant.now());
	}

	/** Represents a single bean-validation error on a request field. */
	public record FieldViolation(String field, String message) {
	}

}
