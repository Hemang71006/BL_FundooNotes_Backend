package com.fundoonotes.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Mail Configuration - Sender Validator Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the sender address rules applied when the mail configuration starts.
 * Verifies explicit-sender handling, the local-only fallback guard, and
 * rejection of blank or malformed addresses in non-local profiles.
 */

class MailConfigurationValidatorTest {

    @Test
    void shouldAcceptExplicitSenderInProductionProfile() {
        MailConfigurationValidator validator = new MailConfigurationValidator(
                "  noreply@example.com  ",
                "prod"
        );

        assertEquals("noreply@example.com", validator.getFromEmail());
    }

    @Test
    void shouldAcceptLocalFallbackInLocalProfile() {
        MailConfigurationValidator validator = new MailConfigurationValidator(
                MailConfigurationValidator.LOCAL_DEFAULT_FROM,
                "local"
        );

        assertEquals(MailConfigurationValidator.LOCAL_DEFAULT_FROM, validator.getFromEmail());
    }

    @Test
    void shouldRejectLocalFallbackOutsideLocalProfiles() {
        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> new MailConfigurationValidator(
                        MailConfigurationValidator.LOCAL_DEFAULT_FROM,
                        "production"
                )
        );

        assertEquals(
                "The local mail sender fallback is not allowed outside local profiles; set MAIL_FROM explicitly",
                exception.getMessage()
        );
    }

    @Test
    void shouldRejectBlankSender() {
        assertThrows(
                IllegalStateException.class,
                () -> new MailConfigurationValidator("   ", "local")
        );
    }

    @Test
    void shouldRejectMalformedSender() {
        assertThrows(
                IllegalStateException.class,
                () -> new MailConfigurationValidator("not-an-address", "local")
        );
    }

    @Test
    void shouldTreatEmptyProfileListAsLocal() {
        assertDoesNotThrow(() -> new MailConfigurationValidator(
                MailConfigurationValidator.LOCAL_DEFAULT_FROM,
                ""
        ));
    }
}
