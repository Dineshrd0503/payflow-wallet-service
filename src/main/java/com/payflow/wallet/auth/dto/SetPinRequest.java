package com.payflow.wallet.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * Request payload for setting or updating a user's 4-to-6-digit wallet transaction PIN.
 */
public record SetPinRequest(@NotBlank @Pattern(
    regexp="\\d{4,6}", message="PIN must be 4 to 6 digits"
) String pin) {

    /** Redacts the plaintext PIN when the record is converted to a string or logged. */
    @Override
    public String toString() {
        return "SetPinRequest[pin=[REDACTED]]";
    }
}
