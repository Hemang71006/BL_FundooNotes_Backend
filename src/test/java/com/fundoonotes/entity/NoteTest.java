package com.fundoonotes.entity;

import com.fundoonotes.entity.Note;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Notes Management - Entity Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the Note entity fields and default status values.
 * Verifies that getters and setters work and that the pre-persist
 * callback populates the creation and update timestamps.
 */

class NoteTest {

    // Tests that the note id can be assigned and retrieved.
    @Test
    void noteIdCanBeSetAndRetrieved() {

        Note note = new Note();
        note.setId(10L);

        assertEquals(10L, note.getId());
    }

    // Tests that the note title can be assigned and retrieved.
    @Test
    void noteTitleCanBeSetAndRetrieved() {

        Note note = new Note();
        note.setTitle("Study Java");

        assertEquals("Study Java", note.getTitle());
    }

    // Tests that the note description can be assigned and retrieved.
    @Test
    void noteDescriptionCanBeSetAndRetrieved() {

        Note note = new Note();
        note.setDescription("Learn Spring Boot");

        assertEquals("Learn Spring Boot", note.getDescription());
    }

    // Tests that pinned, archived, and trashed default to false.
    @Test
    void noteStatusDefaultsToFalse() {

        Note note = new Note();

        assertFalse(note.isPinned());
        assertFalse(note.isArchived());
        assertFalse(note.isTrashed());
    }

    // Tests that the pre-persist callback sets createdAt and updatedAt.
    @Test
    void onCreateSetsCreatedAtAndUpdatedAt() {

        Note note = new Note();
        note.setTitle("Study Java");

        // Simulate the JPA PrePersist callback.
        note.onCreate();

        assertNotNull(note.getCreatedAt());
        assertNotNull(note.getUpdatedAt());
        assertEquals(note.getCreatedAt(), note.getUpdatedAt());
    }
}
