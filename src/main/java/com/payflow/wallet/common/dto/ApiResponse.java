package com.payflow.wallet.common.dto;

/**
 * Generic API response wrapper for success or error payloads.
 */
public record ApiResponse<T>(boolean success, T data, ApiError error) {

	/** Wraps a successful response payload. */
	public static <T> ApiResponse<T> ok(T data) {
		return new ApiResponse<>(true, data, null);
	}

	/** Wraps an error response payload. */
	public static ApiResponse<Void> fail(ApiError error) {
		return new ApiResponse<>(false, null, error);
	}

}
