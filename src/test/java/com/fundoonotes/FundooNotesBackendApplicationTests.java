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
 */

class FundooNotesBackendApplicationTests {

    @Test
    void applicationClassCanBeInstantiated() {
        FundooNotesBackendApplication application = new FundooNotesBackendApplication();
        assertNotNull(application);
    }

    @Test
    void mainMethodIsDeclared() throws NoSuchMethodException {
        assertNotNull(FundooNotesBackendApplication.class.getMethod("main", String[].class));
    }

    @Test
    void applicationIsAnnotatedAsSpringBootApplication() {
        assertTrue(FundooNotesBackendApplication.class.isAnnotationPresent(SpringBootApplication.class));
    }

    @Test
    void applicationClassHasExpectedPackageName() {
        assertEquals("com.fundoonotes", FundooNotesBackendApplication.class.getPackageName());
    }

    @Test
    void applicationClassNameIsStable() {
        assertEquals("FundooNotesBackendApplication", FundooNotesBackendApplication.class.getSimpleName());
    }
}
