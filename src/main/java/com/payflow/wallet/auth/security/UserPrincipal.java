package com.payflow.wallet.auth.security;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.jspecify.annotations.Nullable;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import com.payflow.wallet.auth.domain.User;
import com.payflow.wallet.auth.domain.UserRole;
import com.payflow.wallet.auth.domain.UserStatus;

import lombok.Getter;
import lombok.ToString;

/**
 * Adapts the User JPA entity into Spring Security's UserDetails without coupling persistence to security APIs.
 */
@Getter 
@ToString
public class UserPrincipal implements UserDetails {
    private final UUID id;
    private final String email;
    @ToString.Exclude
    private final String password;
    private final UserRole role;
    private final UserStatus status;

  private UserPrincipal(UUID id, String email, String password, UserRole role, UserStatus status) {
		this.id = id;
		this.email = email;
		this.password = password;
		this.role = role;
		this.status = status;
	}

/** Creates a UserPrincipal snapshot from a persisted User entity. */
public static UserPrincipal from(User user) {
		return new UserPrincipal(
				user.getId(),
				user.getEmail(),
				user.getPasswordHash(),
				user.getRole(),
				user.getStatus()
		);
	}

    /** Maps the user's role into a Spring Security GrantedAuthority ("ROLE_<ROLE>"). */
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_"+role.name()));
    }

   /** Disables authentication when the user status is not ACTIVE. */
   @Override
	public boolean isEnabled() {
		return status == UserStatus.ACTIVE;

}

    /** Returns the user's email address as the Spring Security username. */
    @Override
    public String getUsername() {
        return email;
    }

    /** Returns the user's hashed password for authentication checks. */
    @Override
    public @Nullable String getPassword() {
        return password;
    }

    

}
