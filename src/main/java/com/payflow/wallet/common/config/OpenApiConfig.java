package com.payflow.wallet.common.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configures OpenAPI / Swagger UI metadata exposed at /swagger-ui.html and /v3/api-docs.
 */
@Configuration
public class OpenApiConfig {

	/** Defines the top-level API metadata and Bearer JWT security scheme for Swagger docs. */
	@Bean
	public OpenAPI walletOpenApi() {
		return new OpenAPI()
				.info(new Info()
						.title("Payflow Wallet Service")
						.version("v1")
						.description("Wallets, double-entry ledger, transfers, and top-ups."))
						.components(new Components().addSecuritySchemes(
						"bearerAuth",
						new SecurityScheme()
								.type(SecurityScheme.Type.HTTP)
								.scheme("bearer")
								.bearerFormat("JWT")
				));
	}

}
