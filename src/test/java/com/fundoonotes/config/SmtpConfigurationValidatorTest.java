package com.fundoonotes.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Mail Configuration - SMTP Validator Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the Gmail SMTP safety checks performed at startup.
 * Verifies that Gmail requires authentication, STARTTLS, and app-password
 * credentials, while a local Mailpit host remains usable without credentials.
 */

class SmtpConfigurationValidatorTest {

    @Test
    void shouldAcceptGmailWithAuthenticationStartTlsAndAppPassword() {
        SmtpConfigurationValidator validator = new SmtpConfigurationValidator(
                "smtp.gmail.com", true, true, "user@gmail.com", "app-password-placeholder"
        );

        assertTrue(validator.isGmailHost());
    }

    @Test
    void shouldRejectGmailWithoutAuthentication() {
        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> new SmtpConfigurationValidator(
                        "smtp.gmail.com", false, true, "user@gmail.com", "app-password-placeholder"
                )
        );

        assertTrue(exception.getMessage().contains("authentication and STARTTLS"));
    }

    @Test
    void shouldRejectGmailWithoutStartTls() {
        assertThrows(
                IllegalStateException.class,
                () -> new SmtpConfigurationValidator(
                        "smtp.gmail.com", true, false, "user@gmail.com", "app-password-placeholder"
                )
        );
    }

    @Test
    void shouldRejectGmailWithoutCredentials() {
        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> new SmtpConfigurationValidator("smtp.gmail.com", true, true, "", "")
        );

        assertTrue(exception.getMessage().contains("Google App Password"));
    }

    @Test
    void shouldAllowMailpitWithoutCredentials() {
        SmtpConfigurationValidator validator = assertDoesNotThrow(() -> new SmtpConfigurationValidator(
                "localhost", false, false, "", ""
        ));

        assertEquals(false, validator.isGmailHost());
    }
}
