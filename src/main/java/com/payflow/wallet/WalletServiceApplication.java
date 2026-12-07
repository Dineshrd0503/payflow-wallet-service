package com.payflow.wallet;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
 
/**
 * Entry point for the Payflow Wallet Service; scans @ConfigurationProperties records across modules.
 */
@SpringBootApplication
@ConfigurationPropertiesScan 
public class WalletServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(WalletServiceApplication.class, args);
	}

}
