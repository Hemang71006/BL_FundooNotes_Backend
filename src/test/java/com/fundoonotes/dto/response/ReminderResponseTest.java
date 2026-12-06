package com.fundoonotes.dto.response;

import com.fundoonotes.entity.ReminderStatus;
import com.fundoonotes.util.ReminderTime;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Reminder Integration - Reminder Response Tests
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the reminder response DTO exposed to the frontend.
 * Verifies that lifecycle and delivery fields are faithfully mapped without
 * leaking user or persistence entities.
 */

class ReminderResponseTest {

    // Builds a fully populated response.
    private ReminderResponse response() {

        LocalDateTime now = ReminderTime.now();

        return new ReminderResponse(
                21L,
                10L,
                "Study Java",
                now.plusHours(1),
                ReminderStatus.PENDING,
                now,
                now,
                null,
                2
        );
    }

    // Tests that reminder and note identifiers are exposed.
    @Test
    void exposesIdentifierFields() {

        ReminderResponse response = response();

        assertEquals(21L, response.getId());
        assertEquals(10L, response.getNoteId());
    }

    // Tests that the note title is exposed for display.
    @Test
    void exposesNoteTitle() {

        assertEquals("Study Java", response().getNoteTitle());
    }

    // Tests that the scheduled reminder time is exposed.
    @Test
    void exposesReminderTime() {

        assertNotNull(response().getReminderAt());
    }

    // Tests that the lifecycle status is exposed.
    @Test
    void exposesStatus() {

        assertEquals(ReminderStatus.PENDING, response().getStatus());
    }

    // Tests that creation and update timestamps are exposed.
    @Test
    void exposesAuditTimestamps() {

        ReminderResponse response = response();

        assertNotNull(response.getCreatedAt());
        assertNotNull(response.getUpdatedAt());
    }

    // Tests that delivery bookkeeping is exposed for pending reminders.
    @Test
    void exposesDeliveryBookkeeping() {

        ReminderResponse response = response();

        assertNull(response.getDeliveredAt());
        assertEquals(2, response.getRetryCount());
    }
}
