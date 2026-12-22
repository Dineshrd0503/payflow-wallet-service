package com.payflow.wallet.auth.service;

import java.util.Locale;
import java.util.UUID;

import com.payflow.wallet.auth.security.UserPrincipal;

import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.payflow.wallet.auth.domain.User;
import com.payflow.wallet.auth.domain.UserStatus;
import com.payflow.wallet.auth.dto.AuthResponse;
import com.payflow.wallet.auth.dto.LoginRequest;
import com.payflow.wallet.auth.dto.RefreshTokenRequest;
import com.payflow.wallet.auth.dto.RegisterRequest;
import com.payflow.wallet.auth.dto.SetPinRequest;
import com.payflow.wallet.auth.dto.UserprofileResponse;
import com.payflow.wallet.auth.repository.UserRepository;
import com.payflow.wallet.auth.security.JwtProperties;
import com.payflow.wallet.auth.security.JwtService;
import com.payflow.wallet.common.exception.BusinessException;
import com.payflow.wallet.common.exception.ConflictException;
import com.payflow.wallet.common.exception.ResourceNotFoundException;
import com.payflow.wallet.wallet.service.WalletService;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;

/**
 * Core authentication business logic: user onboarding, password login,
 * refresh-token exchange, profile retrieval, and transaction PIN management.
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;
    private final AuthenticationManager authenticationManager;
    private final WalletService walletService;

    /** Creates a new active user with a BCrypt-hashed password and returns initial JWT tokens. */
    @Transactional 
    public AuthResponse register(RegisterRequest request){
        String normalizedEmail=request.email().trim().toLowerCase(Locale.ROOT);
        if(userRepository.existsByEmailIgnoreCase(normalizedEmail))
                throw new ConflictException("Email is already registered");

        User user=new User(normalizedEmail,
            request.fullName().trim(),
            passwordEncoder.encode(request.password())
        );
        User saved=userRepository.save(user);
        walletService.createWalletForUser(saved.getId());
       return  buildAuthResponse(saved);
    }

    /** Authenticates credentials via Spring Security and issues fresh access and refresh tokens. */
    @Transactional(readOnly=true)
    public AuthResponse login(LoginRequest request){
        Authentication authentication=authenticationManager.authenticate( new UsernamePasswordAuthenticationToken(normalizeEmail(request.email()), request.password()));
        UserPrincipal userPrincipal=(UserPrincipal)authentication.getPrincipal();
        User user=findUserOrThrow(userPrincipal.getId());
        return buildAuthResponse(user);
    }

    /** Validates a REFRESH JWT for an active user and issues a new pair of tokens. */
    @Transactional(readOnly=true)
    public AuthResponse refresh(RefreshTokenRequest request){
        Claims claims;
        try{
            claims=jwtService.parseClaims(request.refreshToken());
        }
        catch(JwtException | IllegalArgumentException ex){
            throw new BusinessException("Invalid or expired refresh token", HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN");
        }
        if(!jwtService.isRefreshToken(claims)){
            throw new BusinessException("Token is not a refresh token", HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN");
        }
        User user=findUserOrThrow(jwtService.extractUserId(claims));
        if(user.getStatus()!=UserStatus.ACTIVE){
            throw new BusinessException("User account is suspended", HttpStatus.FORBIDDEN, "ACCOUNT_SUSPENDED");
        }
        return buildAuthResponse(user);
    }

    /** Returns the public profile summary for the given user ID. */
    @Transactional(readOnly=true)
    public UserprofileResponse getProfile(UUID userId){
        return  UserprofileResponse.from(findUserOrThrow(userId));
    }

    /** Hashes and saves the user's wallet transaction PIN (never stored in plaintext). */
    @Transactional
    public void setPin(UUID userId, SetPinRequest request){
        User user=findUserOrThrow(userId);
        user.setPinHash(passwordEncoder.encode(request.pin()));
        userRepository.save(user);
    }

    /** Trims and lowercases email addresses to enforce case-insensitive uniqueness. */
    private String normalizeEmail(String email){
        return email.trim().toLowerCase(Locale.ROOT);
    }

    /** Loads a user by ID or throws ResourceNotFoundException (HTTP 404). */
    private User findUserOrThrow(UUID userId){
        return userRepository.findById(userId)
        .orElseThrow(()->new ResourceNotFoundException("User Not Found"));
    }
    
    /** Builds an AuthResponse with access token, refresh token, expiry, and safe user profile. */
    private AuthResponse buildAuthResponse(User user){
        UserPrincipal userPrincipal=UserPrincipal.from(user);
        return new AuthResponse(jwtService
            .generateAccessToken(userPrincipal),
            jwtService.generateRefreshToken(userPrincipal),
            "Bearer",
            jwtProperties.accessTokenExpirationMs()/1000,
            UserprofileResponse.from(user)
        );
    }
}
