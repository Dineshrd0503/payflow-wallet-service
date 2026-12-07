package com.payflow.wallet;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

/**
 * Smoke test verifying the Spring Boot application context, Flyway migrations, and JPA validation.
 */
@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class WalletServiceApplicationTests {

	/** Ensures the full application context starts cleanly against an isolated Testcontainers database. */
	@Test
	void contextLoads() {
	}

}
