package com.payflow.wallet.common.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * Enables Spring Data JPA auditing so @CreatedDate and @LastModifiedDate fields populate automatically.
 */
@Configuration
@EnableJpaAuditing
public class AuditingConfig {
}
