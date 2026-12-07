package com.payflow.wallet.common.exception;

import org.springframework.http.HttpStatus;

/**
 * Thrown when a requested entity (user, wallet, transaction) does not exist; maps to HTTP 404.
 */
public class ResourceNotFoundException extends PayflowException {

	public ResourceNotFoundException(String message) {
		super("NOT_FOUND", message, HttpStatus.NOT_FOUND);
	}

}
