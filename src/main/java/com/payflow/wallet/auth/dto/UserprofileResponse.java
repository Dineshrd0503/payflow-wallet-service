package com.payflow.wallet.auth.dto;

import java.time.Instant;
import java.util.UUID;

import com.payflow.wallet.auth.domain.User;
import com.payflow.wallet.auth.domain.UserRole;
import com.payflow.wallet.auth.domain.UserStatus;

/**
 * Public-safe user profile summary returned by auth endpoints (excludes password and PIN hashes).
 */
public record UserprofileResponse(UUID uuid,String email, String fullname,
    UserRole role,UserStatus status,
    boolean pinConfigured,Instant createdAt
) {
    /** Maps a persisted User entity into a safe response DTO, exposing only whether a PIN is set. */
    public static UserprofileResponse from(User user){
        return new UserprofileResponse(user.getId(), user.getEmail(),
         user.getFullName(), user.getRole(), 
         user.getStatus(), user.getPinHash()!=null, 
         user.getCreatedAt());
    }

}
