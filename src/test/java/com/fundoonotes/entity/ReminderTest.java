package com.fundoonotes.entity;

import com.fundoonotes.util.ReminderTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Reminder Integration - Reminder Entity Tests
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the persisted reminder entity defaults and lifecycle callbacks.
 * Verifies status initialization, relationship wiring, retry counters, and
 * timestamp maintenance without a database.
 */

class ReminderTest {

    // Reminder under test.
    private Reminder reminder;

    // Creates a bare reminder for every test.
    @BeforeEach
    void setUp() {

        reminder = new Reminder();
    }

    // Tests that new reminders start in the pending state.
    @Test
    void defaultsToPendingStatus() {

        assertEquals(ReminderStatus.PENDING, reminder.getStatus());
    }

    // Tests that the not-yet-attempted retry counter starts at zero.
    @Test
    void defaultsRetryCountToZero() {

        assertEquals(0, reminder.getRetryCount());
    }

    // Tests that owner and note relationships can be attached.
    @Test
    void storesOwnerAndNoteRelationships() {

        User user = new User();
        user.setId(1L);

        Note note = new Note();
        note.setId(10L);

        reminder.setUser(user);
        reminder.setNote(note);

        assertSame(user, reminder.getUser());
        assertSame(note, reminder.getNote());
    }

    // Tests that the pre-persist callback stamps both timestamps.
    @Test
    void onCreateStampsTimestamps() {

        reminder.onCreate();

        assertNotNull(reminder.getCreatedAt());
        assertNotNull(reminder.getUpdatedAt());
        assertEquals(reminder.getCreatedAt(), reminder.getUpdatedAt());
    }

    // Tests that the pre-update callback refreshes the update timestamp.
    @Test
    void onUpdateRefreshesUpdatedAt() {

        reminder.setCreatedAt(ReminderTime.now().minusDays(1));
        reminder.setUpdatedAt(ReminderTime.now().minusDays(1));

        reminder.onUpdate();

        assertTrue(reminder.getUpdatedAt()
                .isAfter(ReminderTime.now().minusMinutes(1)));
    }

    // Tests that delivery bookkeeping fields retain assigned values.
    @Test
    void storesDeliveryBookkeeping() {

        LocalDateTime deliveredAt = ReminderTime.now();
        LocalDateTime nextAttemptAt = deliveredAt.plusMinutes(5);

        reminder.setDeliveredAt(deliveredAt);
        reminder.setNextAttemptAt(nextAttemptAt);
        reminder.setProcessingStartedAt(deliveredAt);
        reminder.setClaimToken("claim-token");
        reminder.setRetryCount(3);
        reminder.setLastFailure("MAIL_FAILED");
        reminder.setStatus(ReminderStatus.SENT);

        assertEquals(deliveredAt, reminder.getDeliveredAt());
        assertEquals(nextAttemptAt, reminder.getNextAttemptAt());
        assertEquals(deliveredAt, reminder.getProcessingStartedAt());
        assertEquals("claim-token", reminder.getClaimToken());
        assertEquals(3, reminder.getRetryCount());
        assertEquals("MAIL_FAILED", reminder.getLastFailure());
        assertEquals(ReminderStatus.SENT, reminder.getStatus());
    }
}
