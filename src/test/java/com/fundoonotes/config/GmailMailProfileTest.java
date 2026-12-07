package com.fundoonotes.config;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Mail Configuration - Gmail Profile Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Verifies the switchable Gmail SMTP profile.
 * Checks the host, submission port, authenticated STARTTLS flags, certificate
 * trust setting, environment-driven credentials, and configurable sender.
 */

class GmailMailProfileTest {

    // Tests that the Gmail profile targets Google's SMTP host.
    @Test
    void gmailProfileTargetsGmailSmtpHost() throws IOException {

        assertEquals("smtp.gmail.com", load().getProperty("spring.mail.host"));
    }

    // Tests that the profile uses port 587 required by STARTTLS.
    @Test
    void gmailProfileUsesSubmissionPort587() throws IOException {

        assertEquals("587", load().getProperty("spring.mail.port"));
    }

    // Tests that authentication and required STARTTLS are both enabled.
    @Test
    void gmailProfileEnablesAuthenticationAndStartTls() throws IOException {

        Properties properties = load();

        assertEquals("true", properties.getProperty(
                "spring.mail.properties.mail.smtp.auth"));
        assertEquals("true", properties.getProperty(
                "spring.mail.properties.mail.smtp.starttls.enable"));
        assertEquals("true", properties.getProperty(
                "spring.mail.properties.mail.smtp.starttls.required"));
    }

    // Tests that the Gmail certificate is explicitly trusted during TLS.
    @Test
    void gmailProfileTrustsGmailCertificate() throws IOException {

        assertEquals("smtp.gmail.com", load().getProperty(
                "spring.mail.properties.mail.smtp.ssl.trust"));
    }

    // Tests that credentials come from the environment rather than the file.
    @Test
    void gmailProfileReadsCredentialsFromEnvironment() throws IOException {

        Properties properties = load();

        assertEquals("${MAIL_USERNAME:}",
                properties.getProperty("spring.mail.username"));
        assertEquals("${MAIL_PASSWORD:}",
                properties.getProperty("spring.mail.password"));
        assertTrue(!properties.getProperty("spring.mail.password")
                .contains("@gmail.com"));
    }

    // Tests that the sender address is configurable with a safe fallback.
    @Test
    void gmailProfileDeclaresConfigurableSenderFallback() throws IOException {

        assertEquals("${MAIL_FROM:noreply@fundoonotes.local}",
                load().getProperty("app.mail.from"));
    }

    private Properties load() throws IOException {

        Properties properties = new Properties();

        try (InputStream input = new ClassPathResource(
                "application-gmail.properties").getInputStream()) {
            properties.load(input);
        }

        return properties;
    }
}
