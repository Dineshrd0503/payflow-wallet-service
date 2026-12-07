package com.payflow.wallet.auth.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.payflow.wallet.auth.domain.User;

/**
 * Spring Data JPA repository for querying and persisting User entities.
 */
public interface UserRepository extends JpaRepository<User,UUID> {

    /** Finds a user by email regardless of letter case (used for login and user lookup). */
    Optional<User>
    findByEmailIgnoreCase(String email);

    /** Checks case-insensitively whether an email is already registered. */
    boolean
    existsByEmailIgnoreCase(String email);

}
