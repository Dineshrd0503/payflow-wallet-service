package com.payflow.wallet.auth.controller;

import com.payflow.wallet.auth.security.UserPrincipal;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.payflow.wallet.auth.dto.AuthResponse;
import com.payflow.wallet.auth.dto.LoginRequest;
import com.payflow.wallet.auth.dto.RefreshTokenRequest;
import com.payflow.wallet.auth.dto.RegisterRequest;
import com.payflow.wallet.auth.dto.SetPinRequest;
import com.payflow.wallet.auth.dto.UserprofileResponse;
import com.payflow.wallet.auth.service.AuthService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * REST API controller exposing user registration, login, token refresh,
 * authenticated profile lookup, and transaction PIN setup under /api/v1/auth.
 */
@RestController 
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor 
@Tag(name = "Authentication", description = "User registration, login, JWT refresh, and PIN management")
public class AuthController {

    private final AuthService authService;

    /** Registers a new user account and returns HTTP 201 with initial JWT tokens. */
    @Operation(summary = "Register a new user account")
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest registerRequest) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(registerRequest));
    }

    /** Authenticates an existing user and returns HTTP 200 with access and refresh JWTs. */
    @Operation(summary = "Authenticate with email and password")
    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    /** Exchanges a valid refresh JWT for new access and refresh tokens. */
    @Operation(summary = "Exchange a valid refresh token for new JWT tokens")
    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return ResponseEntity.ok(authService.refresh(request));
    }

    /** Returns the currently authenticated user's profile (requires Bearer access token). */
    @Operation(summary = "Get the currently authenticated user's profile", security = @SecurityRequirement(name = "bearerAuth"))
    @GetMapping("/me")
    public ResponseEntity<UserprofileResponse> me(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(authService.getProfile(principal.getId()));
    }

    /** Sets or updates the authenticated user's transaction PIN and returns HTTP 204. */
    @Operation(summary = "Set or update the user's transaction PIN", security = @SecurityRequirement(name = "bearerAuth"))
    @PutMapping("/pin")
    public ResponseEntity<Void> setPin(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody SetPinRequest request) {
        authService.setPin(principal.getId(), request);
        return ResponseEntity.noContent().build();
    }
    

    
    
}
