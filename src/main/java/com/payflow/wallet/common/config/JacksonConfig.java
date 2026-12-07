package com.payflow.wallet.common.config;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Global Jackson JSON configuration for HTTP serialization.
 */
@Configuration
public class JacksonConfig {

	/** Excludes null fields from serialized JSON responses globally. */
	@Bean
	public JsonMapperBuilderCustomizer jsonMapperBuilderCustomizer() {
		return builder -> builder.changeDefaultPropertyInclusion(
				inclusion -> inclusion.withValueInclusion(JsonInclude.Include.NON_NULL));
	}

}
