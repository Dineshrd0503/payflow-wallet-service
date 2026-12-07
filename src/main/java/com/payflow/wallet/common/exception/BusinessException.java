package com.payflow.wallet.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Base runtime exception for domain/business rule violations mapped to HTTP ProblemDetail responses.
 */
public class BusinessException extends RuntimeException {

	private final String errorCode;
	private final HttpStatus httpStatus;

	public BusinessException(String message, HttpStatus httpStatus, String errorCode) {
		super(message);
		this.errorCode = errorCode;
		this.httpStatus = httpStatus;
	}

	public String getErrorCode() {
		return errorCode;
	}

	public HttpStatus getHttpStatus() {
		return httpStatus;
	}
}