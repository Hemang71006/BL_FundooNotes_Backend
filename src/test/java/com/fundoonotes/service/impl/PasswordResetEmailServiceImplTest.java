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

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verify;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Password Recovery - Email Service Implementation Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the password reset OTP email service.
 * Verifies the sender, recipient, subject, OTP value, and expiry text of the
 * generated email and confirms it is handed to the mail sender.
 */

@ExtendWith(MockitoExtension.class)
class PasswordResetEmailServiceImplTest {

    // Mock mail sender that receives the composed message.
    @Mock
    private JavaMailSender mailSender;

    // Service under test.
    private PasswordResetEmailServiceImpl emailService;

    // Creates the service and injects the configured properties.
    @BeforeEach
    void setUp() {

        emailService = new PasswordResetEmailServiceImpl(mailSender);

        ReflectionTestUtils.setField(
                emailService, "fromEmail", "no-reply@fundoonotes.test");

        ReflectionTestUtils.setField(
                emailService, "expirationMinutes", 15L);

        ReflectionTestUtils.setField(
                emailService, "frontendUrl", "http://localhost:5173/reset-password");
    }

    // Captures the message handed to the mail sender.
    private SimpleMailMessage sentMessage() {

        ArgumentCaptor<SimpleMailMessage> captor =
                ArgumentCaptor.forClass(SimpleMailMessage.class);

        verify(mailSender).send(captor.capture());

        return captor.getValue();
    }

    // Tests that the message is delivered to the requested recipient.
    @Test
    void sendsMessageToRecipient() {

        emailService.sendPasswordResetOtp("hemang@example.com", "123456");

        assertArrayEquals(
                new String[]{"hemang@example.com"},
                sentMessage().getTo());
    }

    // Tests that the configured from address is used.
    @Test
    void usesConfiguredFromAddress() {

        emailService.sendPasswordResetOtp("hemang@example.com", "123456");

        assertEquals("no-reply@fundoonotes.test", sentMessage().getFrom());
    }

    // Tests that the message subject identifies a password reset OTP.
    @Test
    void setsPasswordResetOtpSubject() {

        emailService.sendPasswordResetOtp("hemang@example.com", "123456");

        assertEquals("Fundoo Notes - Password Reset OTP",
                sentMessage().getSubject());
    }

    // Tests that the OTP value is embedded in the message body.
    @Test
    void bodyContainsOtp() {

        emailService.sendPasswordResetOtp("hemang@example.com", "654321");

        assertTrue(sentMessage().getText().contains("654321"));
    }

    // Tests that the body mentions the OTP expiry in minutes.
    @Test
    void bodyMentionsExpiry() {

        emailService.sendPasswordResetOtp("hemang@example.com", "123456");

        assertTrue(sentMessage().getText().contains("expires in 15 minutes"));
    }

    // Tests that the body points the user at the configured frontend.
    @Test
    void bodyContainsFrontendUrl() {

        emailService.sendPasswordResetOtp("hemang@example.com", "123456");

        assertTrue(sentMessage().getText()
                .contains("http://localhost:5173/reset-password"));
    }

    // Tests that the body greets the user and identifies the sender.
    @Test
    void bodyContainsGreetingAndSignature() {

        emailService.sendPasswordResetOtp("hemang@example.com", "123456");

        String body = sentMessage().getText();

        assertTrue(body.startsWith("Hello,"));
        assertTrue(body.contains("Do not share this OTP"));
        assertTrue(body.contains("Fundoo Notes Team"));
    }
}
