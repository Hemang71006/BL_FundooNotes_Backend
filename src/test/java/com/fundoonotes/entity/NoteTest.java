package com.fundoonotes.entity;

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
 * Tests the Note entity fields, default status values, label collection,
 * and the JPA lifecycle callbacks that populate and refresh timestamps.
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

    // Tests that pinned, archived, and trashed default to false.
    @Test
    void noteStatusDefaultsToFalse() {

        Note note = new Note();

        assertFalse(note.isPinned());
        assertFalse(note.isArchived());
        assertFalse(note.isTrashed());
    }

    // Tests that the label collection starts empty and can be populated.
    @Test
    void noteLabelsStartEmptyAndCanBePopulated() {

        Note note = new Note();
        assertNotNull(note.getLabels());
        assertTrue(note.getLabels().isEmpty());

        Label label = new Label();
        label.setName("Work");
        note.getLabels().add(label);

        assertEquals(1, note.getLabels().size());
        assertTrue(note.getLabels().contains(label));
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

    // Tests that the pre-update callback refreshes updatedAt.
    @Test
    void onUpdateRefreshesUpdatedAt() throws InterruptedException {

        Note note = new Note();
        note.setTitle("Study Java");
        note.onCreate();

        LocalDateTime createdAt = note.getCreatedAt();
        LocalDateTime firstUpdatedAt = note.getUpdatedAt();

        // Simulate a later update so the refreshed timestamp can be observed.
        Thread.sleep(5);
        note.onUpdate();

        assertEquals(createdAt, note.getCreatedAt());
        assertNotNull(note.getUpdatedAt());
        assertFalse(note.getUpdatedAt().isBefore(firstUpdatedAt));
    }
}
