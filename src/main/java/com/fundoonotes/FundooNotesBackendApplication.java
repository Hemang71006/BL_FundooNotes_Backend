package com.fundoonotes;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Application Bootstrap
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Entry point for the Fundoo Notes Backend Spring Boot application.
 *
 * This class bootstraps the Spring application context and starts the embedded server.
 */

@SpringBootApplication
public class FundooNotesBackendApplication {

	// Application entry point used by the JVM to start Spring Boot.
	public static void main(String[] args) {
		SpringApplication.run(FundooNotesBackendApplication.class, args);
	}

}
