package com.payflow.wallet.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Convenience BusinessException defaulting to HTTP 400 Bad Request for application-level errors.
 */
public class PayflowException extends BusinessException {

	public PayflowException(String code, String message) {
		super(message, HttpStatus.BAD_REQUEST, code);
	}

	public PayflowException(String code, String message, HttpStatus httpStatus) {
		super(message, httpStatus, code);
	}

	/** Alias returning the underlying BusinessException error code. */
	public String getCode() {
		return getErrorCode();
	}

}
