package com.payflow.wallet.auth.security;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.payflow.wallet.auth.repository.UserRepository;

import lombok.RequiredArgsConstructor;

/**
 * Loads user credentials and authorities from PostgreSQL for Spring Security authentication.
 */
@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    /** Looks up a user by normalized email or throws UsernameNotFoundException if absent. */
    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        return userRepository.findByEmailIgnoreCase(email.trim())
                .map(UserPrincipal::from).orElseThrow(() -> new UsernameNotFoundException("User not found"));

    }
}
