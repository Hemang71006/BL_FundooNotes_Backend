package com.fundoonotes.batch;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Spring Batch - Excel Row Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the NoteExcelRow transfer object.
 * Verifies that every spreadsheet column mapped by the reader can be stored
 * and retrieved before the row is converted into a Note entity.
 */

class NoteExcelRowTest {

    // Tests that the owner id can be stored and retrieved.
    @Test
    void userIdCanBeSetAndRetrieved() {

        NoteExcelRow row = new NoteExcelRow();
        row.setUserId(7L);

        assertEquals(7L, row.getUserId());
    }

    // Tests that title and description can be stored and retrieved.
    @Test
    void textFieldsCanBeSetAndRetrieved() {

        NoteExcelRow row = new NoteExcelRow();
        row.setTitle("Imported note");
        row.setDescription("Imported description");

        assertEquals("Imported note", row.getTitle());
        assertEquals("Imported description", row.getDescription());
    }

    // Tests that the pinned flag defaults to false and can be changed.
    @Test
    void pinnedFlagCanBeSet() {

        NoteExcelRow row = new NoteExcelRow();
        assertFalse(row.isPinned());

        row.setPinned(true);

        assertTrue(row.isPinned());
    }

    // Tests that the archived flag defaults to false and can be changed.
    @Test
    void archivedFlagCanBeSet() {

        NoteExcelRow row = new NoteExcelRow();
        assertFalse(row.isArchived());

        row.setArchived(true);

        assertTrue(row.isArchived());
    }

    // Tests that the trashed flag defaults to false and can be changed.
    @Test
    void trashedFlagCanBeSet() {

        NoteExcelRow row = new NoteExcelRow();
        assertFalse(row.isTrashed());

        row.setTrashed(true);

        assertTrue(row.isTrashed());
    }
}
