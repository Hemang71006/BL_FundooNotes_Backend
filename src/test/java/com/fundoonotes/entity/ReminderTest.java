package com.fundoonotes.entity;

import com.fundoonotes.util.ReminderTime;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Reminder Integration - Reminder Entity Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the Reminder entity fields and lifecycle callbacks.
 * Verifies defaults, relationship assignment, and creation and update
 * timestamps generated from the Asia/Kolkata clock.
 */

class ReminderTest {

    // Tests that a new reminder defaults to the pending state.
    @Test
    void newReminderDefaultsToPending() {

        Reminder reminder = new Reminder();

        assertEquals(ReminderStatus.PENDING, reminder.getStatus());
        assertEquals(0, reminder.getRetryCount());
        assertNull(reminder.getDeliveredAt());
    }

    // Tests that note and user relationships can be assigned.
    @Test
    void relationshipsCanBeAssigned() {

        Note note = new Note();
        note.setId(15L);

        User user = new User();
        user.setId(5L);

        Reminder reminder = new Reminder();
        reminder.setNote(note);
        reminder.setUser(user);

        assertSame(note, reminder.getNote());
        assertSame(user, reminder.getUser());
    }

    // Tests that scheduling and delivery fields can be assigned.
    @Test
    void schedulingFieldsCanBeAssigned() {

        LocalDateTime reminderAt = ReminderTime.now().plusHours(1);
        LocalDateTime nextAttemptAt = ReminderTime.now().plusMinutes(2);

        Reminder reminder = new Reminder();
        reminder.setReminderAt(reminderAt);
        reminder.setNextAttemptAt(nextAttemptAt);
        reminder.setClaimToken("claim-token");

        assertEquals(reminderAt, reminder.getReminderAt());
        assertEquals(nextAttemptAt, reminder.getNextAttemptAt());
        assertEquals("claim-token", reminder.getClaimToken());
    }

    // Tests that the pre-persist callback sets both timestamps.
    @Test
    void onCreateSetsCreationAndUpdateTimestamps() {

        Reminder reminder = new Reminder();
        assertNull(reminder.getCreatedAt());

        reminder.onCreate();

        assertNotNull(reminder.getCreatedAt());
        assertNotNull(reminder.getUpdatedAt());
        assertEquals(reminder.getCreatedAt(), reminder.getUpdatedAt());
    }

    // Tests that the pre-update callback refreshes the update timestamp.
    @Test
    void onUpdateRefreshesUpdatedAt() {

        Reminder reminder = new Reminder();
        LocalDateTime past = ReminderTime.now().minusDays(1);
        reminder.setUpdatedAt(past);

        reminder.onUpdate();

        assertNotNull(reminder.getUpdatedAt());
        assertTrue(reminder.getUpdatedAt().isAfter(past));
    }

    // Tests that retry and failure state can be recorded.
    @Test
    void retryStateCanBeRecorded() {

        Reminder reminder = new Reminder();
        reminder.setRetryCount(3);
        reminder.setLastFailure("SMTP_ERROR");
        reminder.setStatus(ReminderStatus.FAILED);

        assertEquals(3, reminder.getRetryCount());
        assertEquals("SMTP_ERROR", reminder.getLastFailure());
        assertEquals(ReminderStatus.FAILED, reminder.getStatus());
    }
}
