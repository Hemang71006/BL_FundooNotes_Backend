package com.fundoonotes.dto.response;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Notes Management - Response DTO Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the NoteResponse DTO returned by the notes API.
 * Verifies that the all-args constructor sets all fields, including the new
 * personalization colour, and that each getter returns the correct value.
 */

class NoteResponseTest {

    private static final LocalDateTime TIMESTAMP =
            LocalDateTime.of(2026, 11, 14, 10, 30);

    // Tests that the all-args constructor sets all fields correctly.
    @Test
    void constructorSetsAllFields() {

        NoteResponse response = new NoteResponse(
                1L,
                "Study Java",
                "Learn Spring Boot",
                true,
                false,
                false,
                TIMESTAMP,
                TIMESTAMP,
                "#ffffff"
        );

        assertEquals(1L, response.getId());
        assertEquals("Study Java", response.getTitle());
        assertEquals("Learn Spring Boot", response.getDescription());
        assertTrue(response.isPinned());
        assertFalse(response.isArchived());
        assertFalse(response.isTrashed());
        assertEquals(TIMESTAMP, response.getCreatedAt());
        assertEquals(TIMESTAMP, response.getUpdatedAt());
        assertEquals("#ffffff", response.getColor());
    }

    // Tests that the id getter returns the assigned value.
    @Test
    void getIdReturnsAssignedValue() {

        NoteResponse response = new NoteResponse(
                42L, "T", "D", false, false, false,
                TIMESTAMP, TIMESTAMP, null);

        assertEquals(42L, response.getId());
    }

    // Tests that the title getter returns the assigned value.
    @Test
    void getTitleReturnsAssignedValue() {

        NoteResponse response = new NoteResponse(
                1L, "Study Java", "D", false, false, false,
                TIMESTAMP, TIMESTAMP, null);

        assertEquals("Study Java", response.getTitle());
    }

    // Tests that the pinned getter returns the assigned value.
    @Test
    void getPinnedReturnsAssignedValue() {

        NoteResponse response = new NoteResponse(
                1L, "T", "D", true, false, false,
                TIMESTAMP, TIMESTAMP, null);

        assertTrue(response.isPinned());
    }

    // Tests that the archived getter returns the assigned value.
    @Test
    void getArchivedReturnsAssignedValue() {

        NoteResponse response = new NoteResponse(
                1L, "T", "D", false, true, false,
                TIMESTAMP, TIMESTAMP, null);

        assertTrue(response.isArchived());
    }

    // Tests that the colour getter exposes the personalization value.
    @Test
    void getColorReturnsAssignedValue() {

        NoteResponse response = new NoteResponse(
                1L, "T", "D", false, false, false,
                TIMESTAMP, TIMESTAMP, "#12AB34");

        assertEquals("#12AB34", response.getColor());
    }

    // Tests that a note without personalization reports a null colour.
    @Test
    void colorCanBeNull() {

        NoteResponse response = new NoteResponse(
                1L, "T", "D", false, false, false,
                TIMESTAMP, TIMESTAMP, null);

        assertNull(response.getColor());
    }
}
