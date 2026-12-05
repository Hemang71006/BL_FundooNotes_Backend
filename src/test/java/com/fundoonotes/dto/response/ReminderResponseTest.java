package com.fundoonotes.dto.response;

import com.fundoonotes.entity.ReminderStatus;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Reminder Integration - Reminder Response Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the ReminderResponse DTO exposed to clients.
 * Verifies that the constructor and getters expose scheduling, lifecycle,
 * and retry details without leaking persistence entities.
 */

class ReminderResponseTest {

    // Builds a sample response with a fixed timestamp.
    private ReminderResponse response() {

        LocalDateTime now = LocalDateTime.of(2026, 11, 27, 10, 30);

        return new ReminderResponse(
                1L, 15L, "Test Note", now.plusHours(1),
                ReminderStatus.PENDING, now, now, null, 2
        );
    }

    // Tests that the reminder id is exposed.
    @Test
    void idIsExposed() {

        assertEquals(1L, response().getId());
    }

    // Tests that the note id and title are exposed.
    @Test
    void noteDetailsAreExposed() {

        assertEquals(15L, response().getNoteId());
        assertEquals("Test Note", response().getNoteTitle());
    }

    // Tests that the reminder time and status are exposed.
    @Test
    void scheduleAndStatusAreExposed() {

        ReminderResponse response = response();

        assertEquals(LocalDateTime.of(2026, 11, 27, 11, 30), response.getReminderAt());
        assertEquals(ReminderStatus.PENDING, response.getStatus());
    }

    // Tests that creation and update timestamps are exposed.
    @Test
    void timestampsAreExposed() {

        ReminderResponse response = response();

        assertEquals(LocalDateTime.of(2026, 11, 27, 10, 30), response.getCreatedAt());
        assertEquals(LocalDateTime.of(2026, 11, 27, 10, 30), response.getUpdatedAt());
    }

    // Tests that the retry count is exposed.
    @Test
    void retryCountIsExposed() {

        assertEquals(2, response().getRetryCount());
    }

    // Tests that a delivered timestamp is exposed when present.
    @Test
    void deliveredAtIsExposed() {

        LocalDateTime now = LocalDateTime.of(2026, 11, 27, 12, 0);

        ReminderResponse response = new ReminderResponse(
                2L, 16L, "Delivered", now, ReminderStatus.SENT,
                now, now, now, 0);

        assertEquals(now, response.getDeliveredAt());
    }
}
