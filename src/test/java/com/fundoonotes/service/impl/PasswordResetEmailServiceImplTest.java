package com.fundoonotes.service.impl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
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
 * Tests the password reset email implementation.
 * Verifies that a mail message is sent with the configured sender, the target
 * recipient, the expected subject, and a body containing the reset link.
 */

@ExtendWith(MockitoExtension.class)
class PasswordResetEmailServiceImplTest {

    // Mocks the JavaMailSender so no SMTP server is required.
    @Mock
    private JavaMailSender mailSender;

    // Injects the mock into the email service under test.
    @InjectMocks
    private PasswordResetEmailServiceImpl emailService;

    // Configures the sender address used by the service.
    @BeforeEach
    void setUp() {

        ReflectionTestUtils.setField(emailService, "fromEmail", "no-reply@fundoonotes.com");
    }

    // Tests that sending a reset email triggers the mail sender.
    @Test
    void sendPasswordResetEmailSendsMessage() {

        emailService.sendPasswordResetEmail("hemang@example.com", "http://reset?token=abc");

        verify(mailSender).send(org.mockito.ArgumentMatchers.any(SimpleMailMessage.class));
    }

    // Tests that the sender and recipient are set correctly.
    @Test
    void messageHasConfiguredSenderAndRecipient() {

        emailService.sendPasswordResetEmail("hemang@example.com", "http://reset?token=abc");

        SimpleMailMessage message = captureMessage();

        assertEquals("no-reply@fundoonotes.com", message.getFrom());
        assertNotNull(message.getTo());
        assertEquals("hemang@example.com", message.getTo()[0]);
    }

    // Tests that the subject identifies the password reset email.
    @Test
    void messageHasPasswordResetSubject() {

        emailService.sendPasswordResetEmail("hemang@example.com", "http://reset?token=abc");

        SimpleMailMessage message = captureMessage();

        assertEquals("Fundoo Notes - Password Reset", message.getSubject());
    }

    // Tests that the body contains the reset link supplied by the service.
    @Test
    void messageBodyContainsResetLink() {

        String resetLink = "http://localhost:3000/reset-password?token=abc123";

        emailService.sendPasswordResetEmail("hemang@example.com", resetLink);

        SimpleMailMessage message = captureMessage();

        assertNotNull(message.getText());
        assertTrue(message.getText().contains(resetLink));
    }

    // Tests that the body explains the expiry and the ignored-request case.
    @Test
    void messageBodyContainsExpiryAndSafetyNotice() {

        emailService.sendPasswordResetEmail("hemang@example.com", "http://reset?token=abc");

        SimpleMailMessage message = captureMessage();

        assertTrue(message.getText().contains("expires in 15 minutes"));
        assertTrue(message.getText().contains("If you did not request this reset"));
    }

    // Captures the message passed to the mocked mail sender.
    private SimpleMailMessage captureMessage() {

        ArgumentCaptor<SimpleMailMessage> captor =
                ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        return captor.getValue();
    }
}
