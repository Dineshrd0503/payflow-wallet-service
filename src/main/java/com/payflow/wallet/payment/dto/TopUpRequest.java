package com.payflow.wallet.payment.dto;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;


/**
 * Request payload for adding funds to the authenticated user's wallet (amount in minor units, e.g., paise).
 */
public record TopUpRequest(@Positive(message = "Amount must be greater than zero")
long amount,@Size(max=255,message="Description must be at most 255 characters") String description) {
    
}
