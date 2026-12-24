package com.payflow.wallet.payment.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Request payload for a peer-to-peer wallet transfer identified by recipient email and authorized with a PIN.
 */
public record TransferRequest(
        @NotBlank(message = "Recipient email is required") @Email(message = "Recipient email must be valid") String recipientEmail,
        @Positive(message = "Amount must be greater than zero") long amount,
        @NotBlank(message = "PIN is required") @Pattern(regexp = "\\d{4,6}", message = "PIN must be 4 to 6 digits") String pin,
        @Size(max = 255, message = "Description must be at most 255 characters") String description) {

    /** Redacts the plaintext PIN when the record is converted to a string or logged. */
    @Override
    public String toString() {
        return "TransferRequest[recipientEmail=" + recipientEmail
                + ", amount=" + amount
                + ", pin=[REDACTED]"
                + ", description=" + description + "]";
    }
}