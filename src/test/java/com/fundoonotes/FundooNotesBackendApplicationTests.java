package com.fundoonotes;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Application Bootstrap
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests for the Fundoo Notes Backend application entry point.
 *
 * This class verifies bootstrap metadata and basic instantiation behavior.
 */

class FundooNotesBackendApplicationTests {

	// Verifies the application class can be instantiated.
	@Test
	void applicationClassCanBeInstantiated() {
		FundooNotesBackendApplication application = new FundooNotesBackendApplication();
		assertNotNull(application);
	}

	// Verifies the main method exists and is public static.
	@Test
	void mainMethodIsDeclared() throws NoSuchMethodException {
		assertNotNull(FundooNotesBackendApplication.class.getMethod("main", String[].class));
	}

	// Verifies the SpringBootApplication annotation is present.
	@Test
	void applicationIsAnnotatedAsSpringBootApplication() {
		assertTrue(FundooNotesBackendApplication.class.isAnnotationPresent(SpringBootApplication.class));
	}

	// Verifies the application class resides in the base package.
	@Test
	void applicationClassHasExpectedPackageName() {
		assertEquals("com.fundoonotes", FundooNotesBackendApplication.class.getPackageName());
	}

	// Verifies the class name is stable for frontend/tooling references.
	@Test
	void applicationClassNameIsStable() {
		assertEquals("FundooNotesBackendApplication", FundooNotesBackendApplication.class.getSimpleName());
	}
}
