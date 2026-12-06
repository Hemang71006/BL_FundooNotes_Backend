package com.fundoonotes.batch;

import com.fundoonotes.entity.Note;
import com.fundoonotes.entity.User;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Excel Item Processor - Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the batch processor that validates spreadsheet rows and converts
 * them into Note entities. Verifies user id, title, and user existence
 * validation together with field copying for valid rows.
 */

@ExtendWith(MockitoExtension.class)
class NoteItemProcessorTest {

    // Mock entity manager used to resolve the note owner.
    @Mock
    private EntityManager entityManager;

    // Processor under test.
    private NoteItemProcessor processor;

    // Creates the processor with the mocked entity manager.
    @BeforeEach
    void setUp() {

        processor = new NoteItemProcessor(entityManager);
    }

    // Builds a valid spreadsheet row.
    private NoteExcelRow validRow() {

        NoteExcelRow row = new NoteExcelRow();
        row.setUserId(7L);
        row.setTitle("Imported note");
        row.setDescription("Imported description");
        return row;
    }

    // Builds a user with the supplied id.
    private User user(Long id) {

        User user = new User();
        user.setId(id);
        return user;
    }

    // Tests that a null user id is rejected.
    @Test
    void rejectsNullUserId() {

        NoteExcelRow row = validRow();
        row.setUserId(null);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class, () -> processor.process(row));

        assertEquals("Invalid user ID", exception.getMessage());
    }

    // Tests that a non-positive user id is rejected.
    @Test
    void rejectsNonPositiveUserId() {

        NoteExcelRow row = validRow();
        row.setUserId(0L);

        assertThrows(IllegalArgumentException.class, () -> processor.process(row));
    }

    // Tests that a blank title is rejected.
    @Test
    void rejectsBlankTitle() {

        NoteExcelRow row = validRow();
        row.setTitle("   ");

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class, () -> processor.process(row));

        assertEquals("Note title is required", exception.getMessage());
    }

    // Tests that a title longer than the column limit is rejected.
    @Test
    void rejectsTitleLongerThanColumnLimit() {

        NoteExcelRow row = validRow();
        row.setTitle("x".repeat(256));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class, () -> processor.process(row));

        assertEquals("Title cannot exceed 255 characters", exception.getMessage());
    }

    // Tests that a row referencing an unknown user is rejected.
    @Test
    void rejectsUnknownUser() {

        NoteExcelRow row = validRow();

        when(entityManager.find(User.class, 7L)).thenReturn(null);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class, () -> processor.process(row));

        assertEquals("User does not exist", exception.getMessage());
    }

    // Tests that a valid row is converted into a Note entity.
    @Test
    void convertsValidRowToNote() {

        NoteExcelRow row = validRow();
        row.setTitle("  Imported note  ");
        row.setPinned(true);
        row.setArchived(false);
        row.setTrashed(true);

        User owner = user(7L);

        when(entityManager.find(User.class, 7L)).thenReturn(owner);

        Note note = processor.process(row);

        assertEquals("Imported note", note.getTitle());
        assertEquals("Imported description", note.getDescription());
        assertTrue(note.isPinned());
        assertFalse(note.isArchived());
        assertTrue(note.isTrashed());
        assertSame(owner, note.getUser());

        verify(entityManager).find(User.class, 7L);
    }

    // Tests that a title of exactly 255 characters is accepted.
    @Test
    void acceptsTitleAtColumnLimit() {

        NoteExcelRow row = validRow();
        row.setTitle("x".repeat(255));

        when(entityManager.find(User.class, 7L)).thenReturn(user(7L));

        Note note = processor.process(row);

        assertEquals(255, note.getTitle().length());
    }
}
