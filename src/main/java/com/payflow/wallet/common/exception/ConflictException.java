package com.payflow.wallet.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Thrown when a request conflicts with existing state (e.g. duplicate email or idempotency key); maps to HTTP 409.
 */
public class ConflictException extends PayflowException {

	public ConflictException(String message) {
		super("CONFLICT", message, HttpStatus.CONFLICT);
	}

}
