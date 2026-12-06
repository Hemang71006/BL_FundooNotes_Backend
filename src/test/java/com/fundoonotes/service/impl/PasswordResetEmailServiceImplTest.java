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
 * Tests the password reset email service.
 * Verifies the sender, recipient, subject, and body of the generated
 * reset email and confirms it is handed to the mail sender.
 */

@ExtendWith(MockitoExtension.class)
class PasswordResetEmailServiceImplTest {

    // Mock mail sender that receives the composed message.
    @Mock
    private JavaMailSender mailSender;

    // Service under test.
    private PasswordResetEmailServiceImpl emailService;

    // Creates the service and injects the configured from address.
    @BeforeEach
    void setUp() {

        emailService = new PasswordResetEmailServiceImpl(mailSender);

        ReflectionTestUtils.setField(
                emailService, "fromEmail", "no-reply@fundoonotes.test");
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

        emailService.sendPasswordResetEmail(
                "hemang@example.com", "https://fundoonotes.test/reset?token=abc");

        assertArrayEquals(
                new String[]{"hemang@example.com"},
                sentMessage().getTo());
    }

    // Tests that the configured from address is used.
    @Test
    void usesConfiguredFromAddress() {

        emailService.sendPasswordResetEmail(
                "hemang@example.com", "https://fundoonotes.test/reset?token=abc");

        assertEquals("no-reply@fundoonotes.test", sentMessage().getFrom());
    }

    // Tests that the message subject identifies a password reset.
    @Test
    void setsPasswordResetSubject() {

        emailService.sendPasswordResetEmail(
                "hemang@example.com", "https://fundoonotes.test/reset?token=abc");

        assertEquals("Fundoo Notes - Password Reset", sentMessage().getSubject());
    }

    // Tests that the reset link is embedded in the message body.
    @Test
    void bodyContainsResetLink() {

        String link = "https://fundoonotes.test/reset?token=unique-token-value";

        emailService.sendPasswordResetEmail("hemang@example.com", link);

        assertTrue(sentMessage().getText().contains(link));
    }

    // Tests that the body mentions the reset link expiry.
    @Test
    void bodyMentionsExpiry() {

        emailService.sendPasswordResetEmail(
                "hemang@example.com", "https://fundoonotes.test/reset?token=abc");

        assertTrue(sentMessage().getText().contains("expires in 15 minutes"));
    }

    // Tests that the body greets the user and identifies the sender.
    @Test
    void bodyContainsGreetingAndSignature() {

        emailService.sendPasswordResetEmail(
                "hemang@example.com", "https://fundoonotes.test/reset?token=abc");

        String body = sentMessage().getText();

        assertTrue(body.startsWith("Hello,"));
        assertTrue(body.contains("Fundoo Notes Team"));
    }
}
