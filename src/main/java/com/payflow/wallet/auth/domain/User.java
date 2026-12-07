package com.payflow.wallet.auth.domain;

import java.time.Instant;
import java.util.UUID;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * JPA entity mapped to the "users" table storing account credentials, transaction PIN hash, role, and status.
 */
@Entity 
@Getter 
@Setter 
@ToString
@NoArgsConstructor(access=AccessLevel.PROTECTED)
@EntityListeners(AuditingEntityListener.class)
@Table(name="users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable=false,unique=true,length=255)
    private String email;

    @Column(name = "full_name", nullable = false, length = 150)
	private String fullName;

	@ToString.Exclude
	@Column(name = "password_hash", nullable = false, length = 255)
	private String passwordHash;

	@ToString.Exclude
    @Column(name="pin_hash",length=255)
    private String pinHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable=false,length=30)
    private UserRole role=UserRole.USER;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable=false,length=30)
    private UserStatus status=UserStatus.ACTIVE;

    @CreatedDate
	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@LastModifiedDate
	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

    public User(String email, String fullName, String passwordHash) {
		this.email = email;
		this.fullName = fullName;
		this.passwordHash = passwordHash;
	}




}
