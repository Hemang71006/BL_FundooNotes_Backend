package com.fundoonotes.messaging;

import com.fundoonotes.entity.User;
import com.fundoonotes.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Messaging - User Registration Consumer Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the JMS consumer that sends welcome emails after registration.
 * Verifies successful delivery, sender and recipient fields, and rejection of
 * malformed or unknown-user messages.
 */

class UserRegistrationJmsConsumerTest {

    private UserRepository userRepository;
    private JavaMailSender mailSender;

    private UserRegistrationJmsConsumer consumer;

    @BeforeEach
    void setUp() {

        userRepository = mock(UserRepository.class);
        mailSender = mock(JavaMailSender.class);

        consumer = new UserRegistrationJmsConsumer(
                userRepository,
                mailSender,
                "noreply@example.com"
        );
    }

    @Test
    void shouldSendWelcomeEmailForRegistrationMessage() {

        User user = new User();
        user.setId(10L);
        user.setFirstName("Test");
        user.setEmail("test@example.com");

        when(userRepository.findById(10L))
                .thenReturn(Optional.of(user));

        Map<String, Object> message = Map.of(
                "userId", 10L,
                "eventType", "USER_REGISTERED",
                "registeredAt", "2026-11-15T10:30:00"
        );

        assertDoesNotThrow(
                () -> consumer.receiveRegistrationMessage(message)
        );

        verify(mailSender).send(any(SimpleMailMessage.class));
    }

    // Tests that the welcome email uses the configured sender and user.
    @Test
    void shouldAddressWelcomeEmailToRegisteredUser() {

        User user = new User();
        user.setId(11L);
        user.setFirstName("Hemang");
        user.setEmail("hemang@example.com");

        when(userRepository.findById(11L)).thenReturn(Optional.of(user));

        consumer.receiveRegistrationMessage(Map.of("userId", 11L));

        org.mockito.ArgumentCaptor<SimpleMailMessage> captor =
                org.mockito.ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());

        SimpleMailMessage mail = captor.getValue();

        org.junit.jupiter.api.Assertions.assertEquals("noreply@example.com", mail.getFrom());
        org.junit.jupiter.api.Assertions.assertEquals("hemang@example.com", mail.getTo()[0]);
        org.junit.jupiter.api.Assertions.assertEquals(
                "Welcome to Fundoo Notes!", mail.getSubject());
        org.junit.jupiter.api.Assertions.assertTrue(mail.getText().contains("Hemang"));
    }

    // Tests that a message without a user id is rejected.
    @Test
    void shouldRejectMessageWithoutUserId() {

        org.junit.jupiter.api.Assertions.assertThrows(
                IllegalArgumentException.class,
                () -> consumer.receiveRegistrationMessage(Map.of("eventType", "USER_REGISTERED"))
        );
    }

    // Tests that a message for an unknown user is rejected.
    @Test
    void shouldRejectUnknownUser() {

        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        org.junit.jupiter.api.Assertions.assertThrows(
                IllegalArgumentException.class,
                () -> consumer.receiveRegistrationMessage(Map.of("userId", 99L))
        );
    }

    // Tests that a string user id is accepted.
    @Test
    void shouldAcceptStringUserId() {

        User user = new User();
        user.setId(12L);
        user.setFirstName("Test");
        user.setEmail("test@example.com");

        when(userRepository.findById(12L)).thenReturn(Optional.of(user));

        consumer.receiveRegistrationMessage(Map.of("userId", "12"));

        verify(mailSender).send(any(SimpleMailMessage.class));
    }
}