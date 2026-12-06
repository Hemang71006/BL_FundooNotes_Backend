package com.fundoonotes.messaging;

import com.fundoonotes.entity.User;
import com.fundoonotes.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : JMS Messaging - User Registration Consumer Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the JMS consumer that sends a welcome email after registration.
 * Verifies message validation, user lookup, email composition, and
 * propagation of invalid or missing registration payloads.
 */

@ExtendWith(MockitoExtension.class)
class UserRegistrationJmsConsumerTest {

    // Mock repository used to look up the registered user.
    @Mock
    private UserRepository userRepository;

    // Mock mail sender that receives the welcome email.
    @Mock
    private JavaMailSender mailSender;

    // Consumer under test.
    private UserRegistrationJmsConsumer consumer;

    // Creates the consumer with the mocked dependencies.
    @BeforeEach
    void setUp() {

        consumer = new UserRegistrationJmsConsumer(
                userRepository, mailSender, "no-reply@fundoonotes.test");
    }

    // Builds a registered user with the supplied id.
    private User user(Long id) {

        User user = new User();
        user.setId(id);
        user.setFirstName("Hemang");
        user.setEmail("hemang@example.com");
        return user;
    }

    // Builds a registration message with the supplied user id value.
    private Map<String, Object> message(Object userId) {

        Map<String, Object> message = new HashMap<>();
        message.put("userId", userId);
        return message;
    }

    // Captures the welcome email handed to the mail sender.
    private SimpleMailMessage sentMessage() {

        ArgumentCaptor<SimpleMailMessage> captor =
                ArgumentCaptor.forClass(SimpleMailMessage.class);

        verify(mailSender).send(captor.capture());

        return captor.getValue();
    }

    // Tests that a welcome email is sent to the registered user.
    @Test
    void sendsWelcomeEmailToRegisteredUser() {

        when(userRepository.findById(11L))
                .thenReturn(Optional.of(user(11L)));

        consumer.receiveRegistrationMessage(message(11L));

        assertArrayEquals(
                new String[]{"hemang@example.com"},
                sentMessage().getTo());
    }

    // Tests that the welcome email uses the configured from address.
    @Test
    void usesConfiguredFromAddress() {

        when(userRepository.findById(11L))
                .thenReturn(Optional.of(user(11L)));

        consumer.receiveRegistrationMessage(message(11L));

        assertEquals("no-reply@fundoonotes.test", sentMessage().getFrom());
    }

    // Tests that the welcome email subject is set.
    @Test
    void setsWelcomeSubject() {

        when(userRepository.findById(11L))
                .thenReturn(Optional.of(user(11L)));

        consumer.receiveRegistrationMessage(message(11L));

        assertEquals("Welcome to Fundoo Notes!", sentMessage().getSubject());
    }

    // Tests that the welcome body greets the user by first name.
    @Test
    void bodyGreetsUserByFirstName() {

        when(userRepository.findById(11L))
                .thenReturn(Optional.of(user(11L)));

        consumer.receiveRegistrationMessage(message(11L));

        String body = sentMessage().getText();

        assertTrue(body.contains("Hello Hemang"));
        assertTrue(body.contains("Welcome to Fundoo Notes"));
    }

    // Tests that a string user id is accepted.
    @Test
    void acceptsStringUserId() {

        when(userRepository.findById(11L))
                .thenReturn(Optional.of(user(11L)));

        consumer.receiveRegistrationMessage(message("11"));

        verify(userRepository).findById(11L);
        verify(mailSender).send(any(SimpleMailMessage.class));
    }

    // Tests that a message without a user id is rejected.
    @Test
    void rejectsMessageWithoutUserId() {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> consumer.receiveRegistrationMessage(new HashMap<>()));

        assertEquals("Registration message does not contain userId",
                exception.getMessage());
        verifyNoInteractions(mailSender);
    }

    // Tests that an unknown user is rejected.
    @Test
    void rejectsUnknownUser() {

        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> consumer.receiveRegistrationMessage(message(99L)));

        assertTrue(exception.getMessage().contains("Registered user not found"));
        verifyNoInteractions(mailSender);
    }

    // Tests that mail sender failures propagate to the JMS listener.
    @Test
    void propagatesMailSenderFailure() {

        when(userRepository.findById(11L))
                .thenReturn(Optional.of(user(11L)));
        doThrow(new IllegalStateException("mail down"))
                .when(mailSender).send(any(SimpleMailMessage.class));

        assertThrows(IllegalStateException.class,
                () -> consumer.receiveRegistrationMessage(message(11L)));
    }
}
