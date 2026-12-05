package com.fundoonotes.service.impl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Password Recovery - Email Service Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the password reset OTP email service.
 * Verifies the configured sender and recipient, subject line, OTP body,
 * expiration text, frontend URL, and the guidance not to share the code.
 */

@ExtendWith(MockitoExtension.class)
class PasswordResetEmailServiceImplTest {

    // Mock mail sender so no SMTP server is required.
    @Mock
    private JavaMailSender mailSender;

    // Service under test.
    private PasswordResetEmailServiceImpl service;

    // Builds the service with representative configuration values.
    @BeforeEach
    void setUp() {

        service = new PasswordResetEmailServiceImpl(mailSender);
        ReflectionTestUtils.setField(service, "fromEmail", "noreply@example.com");
        ReflectionTestUtils.setField(service, "frontendUrl", "http://localhost:5173");
        ReflectionTestUtils.setField(service, "expirationMinutes", 15L);
    }

    // Captures the mail message sent by the service.
    private SimpleMailMessage sentMessage() {

        ArgumentCaptor<SimpleMailMessage> captor =
                ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        return captor.getValue();
    }

    // Tests that the configured frontend URL is used without assuming a route.
    @Test
    void shouldIncludeConfiguredFrontendUrlWithoutAssumingRoute() {

        service.sendPasswordResetOtp("user@example.com", "123456");

        String emailText = sentMessage().getText();

        assertTrue(emailText.contains("123456"));
        assertTrue(emailText.contains("http://localhost:5173"));
        assertFalse(emailText.contains("localhost:3000"));
        assertFalse(emailText.contains("/reset-password"));
    }

    // Tests that the sender and recipient are set from configuration and input.
    @Test
    void shouldSetSenderAndRecipient() {

        service.sendPasswordResetOtp("user@example.com", "123456");

        SimpleMailMessage message = sentMessage();

        assertEquals("noreply@example.com", message.getFrom());
        assertEquals("user@example.com", message.getTo()[0]);
    }

    // Tests that the subject identifies the password reset email.
    @Test
    void shouldUsePasswordResetSubject() {

        service.sendPasswordResetOtp("user@example.com", "123456");

        assertEquals(
                "Fundoo Notes - Password Reset OTP",
                sentMessage().getSubject());
    }

    // Tests that the OTP is embedded in the message body.
    @Test
    void shouldEmbedOtpInBody() {

        service.sendPasswordResetOtp("user@example.com", "987654");

        assertTrue(sentMessage().getText().contains("987654"));
    }

    // Tests that the configured expiration window appears in the body.
    @Test
    void shouldMentionConfiguredExpiration() {

        ReflectionTestUtils.setField(service, "expirationMinutes", 30L);

        service.sendPasswordResetOtp("user@example.com", "123456");

        assertTrue(sentMessage().getText().contains("30 minutes"));
    }

    // Tests that the email warns the recipient not to share the OTP.
    @Test
    void shouldWarnRecipientNotToShareOtp() {

        service.sendPasswordResetOtp("user@example.com", "123456");

        String emailText = sentMessage().getText();

        assertNotNull(emailText);
        assertTrue(emailText.contains("Do not share this OTP"));
    }
}
