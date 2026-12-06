package com.fundoonotes.messaging.rabbitmq;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.TaskScheduler;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : RabbitMQ Messaging - Consumer Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the reminder queue consumer.
 * Verifies payload parsing, reminder scheduling, reminder email composition,
 * and rejection of invalid reminder dates.
 */

@ExtendWith(MockitoExtension.class)
class ReminderConsumerTest {

    // Mock scheduler that receives the delayed reminder task.
    @Mock
    private TaskScheduler taskScheduler;

    // Mock mail sender that receives the reminder email.
    @Mock
    private JavaMailSender mailSender;

    // Consumer under test.
    private ReminderConsumer consumer;

    // Creates the consumer with the mocked dependencies.
    @BeforeEach
    void setUp() {

        consumer = new ReminderConsumer(
                taskScheduler, mailSender, "no-reply@fundoonotes.test");
    }

    // Builds a complete reminder message.
    private Map<String, Object> message() {

        Map<String, Object> message = new HashMap<>();
        message.put("noteId", 15L);
        message.put("userEmail", "hemang@example.com");
        message.put("noteTitle", "Project plan");
        message.put("reminderAt", "2026-11-14T10:30");
        return message;
    }

    // Captures the scheduled task and returns it.
    private Runnable captureScheduledTask() {

        ArgumentCaptor<Runnable> captor = ArgumentCaptor.forClass(Runnable.class);

        verify(taskScheduler).schedule(captor.capture(), any(Instant.class));

        return captor.getValue();
    }

    // Captures the reminder email handed to the mail sender.
    private SimpleMailMessage sentMessage() {

        ArgumentCaptor<SimpleMailMessage> captor =
                ArgumentCaptor.forClass(SimpleMailMessage.class);

        verify(mailSender).send(captor.capture());

        return captor.getValue();
    }

    // Tests that the reminder is scheduled for the parsed local time.
    @Test
    void schedulesReminderForParsedTime() {

        ArgumentCaptor<Instant> instantCaptor =
                ArgumentCaptor.forClass(Instant.class);

        consumer.receiveReminder(message());

        verify(taskScheduler).schedule(
                any(Runnable.class), instantCaptor.capture());

        Instant expected = LocalDateTime.parse("2026-11-14T10:30")
                .atZone(ZoneId.systemDefault())
                .toInstant();

        assertEquals(expected, instantCaptor.getValue());
    }

    // Tests that running the scheduled task sends the reminder email.
    @Test
    void scheduledTaskSendsReminderEmail() {

        consumer.receiveReminder(message());

        captureScheduledTask().run();

        assertArrayEquals(
                new String[]{"hemang@example.com"},
                sentMessage().getTo());
    }

    // Tests that the reminder email identifies the note.
    @Test
    void reminderEmailContainsNoteDetails() {

        consumer.receiveReminder(message());

        captureScheduledTask().run();

        SimpleMailMessage email = sentMessage();

        assertEquals("Fundoo Notes - Note Reminder", email.getSubject());
        assertTrue(email.getText().contains("Project plan"));
        assertTrue(email.getText().contains("Note ID: 15"));
    }

    // Tests that the reminder email uses the configured from address.
    @Test
    void usesConfiguredFromAddress() {

        consumer.receiveReminder(message());

        captureScheduledTask().run();

        assertEquals("no-reply@fundoonotes.test", sentMessage().getFrom());
    }

    // Tests that an invalid reminder date is rejected.
    @Test
    void rejectsInvalidReminderDate() {

        Map<String, Object> message = message();
        message.put("reminderAt", "not-a-date");

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> consumer.receiveReminder(message));

        assertEquals("Invalid reminder date in RabbitMQ message",
                exception.getMessage());
        verifyNoInteractions(taskScheduler);
    }

    // Tests that a message without a note id is rejected.
    @Test
    void rejectsMessageWithoutNoteId() {

        Map<String, Object> message = message();
        message.remove("noteId");

        assertThrows(NullPointerException.class,
                () -> consumer.receiveReminder(message));

        verifyNoInteractions(taskScheduler);
    }

    // Tests that reminder email failures are logged and not rethrown.
    @Test
    void scheduledTaskSwallowsMailFailure() {

        consumer.receiveReminder(message());

        doThrow(new IllegalStateException("mail down"))
                .when(mailSender).send(any(SimpleMailMessage.class));

        Runnable task = captureScheduledTask();

        assertDoesNotThrow(task::run);
    }
}
