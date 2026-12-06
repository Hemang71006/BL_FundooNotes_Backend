package com.fundoonotes.service.impl;

import com.fundoonotes.entity.Note;
import com.fundoonotes.entity.User;
import com.fundoonotes.repository.NoteRepository;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayInputStream;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Excel Export - Service Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the note Excel export service.
 * Verifies the generated workbook header, note rows, status flags, handling
 * of missing descriptions, and empty exports.
 */

@ExtendWith(MockitoExtension.class)
class NoteExcelServiceImplTest {

    // Mock repository used to supply the user's notes.
    @Mock
    private NoteRepository noteRepository;

    // Service under test.
    private NoteExcelServiceImpl service;

    // Creates the service with the mocked repository.
    @BeforeEach
    void setUp() {

        service = new NoteExcelServiceImpl(noteRepository);
    }

    // Builds a note with the supplied values.
    private Note note(long id, String title, String description,
                      boolean pinned, boolean archived, boolean trashed) {

        User user = new User();
        user.setId(1L);

        LocalDateTime now = LocalDateTime.of(2026, 11, 14, 10, 30);

        Note note = new Note();
        note.setId(id);
        note.setTitle(title);
        note.setDescription(description);
        note.setPinned(pinned);
        note.setArchived(archived);
        note.setTrashed(trashed);
        note.setUser(user);
        note.setCreatedAt(now);
        note.setUpdatedAt(now);

        return note;
    }

    // Tests that the repository is queried for the requested user.
    @Test
    void exportNotesQueriesUserNotes() throws Exception {

        when(noteRepository.findAllByUser_Id(1L)).thenReturn(List.of());

        service.exportNotes(1L);

        verify(noteRepository).findAllByUser_Id(1L);
    }

    // Tests that the workbook contains the expected header row.
    @Test
    void exportNotesWritesHeaderRow() throws Exception {

        when(noteRepository.findAllByUser_Id(1L)).thenReturn(List.of());

        byte[] bytes = service.exportNotes(1L);

        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            Row header = workbook.getSheetAt(0).getRow(0);

            assertEquals("id", header.getCell(0).getStringCellValue());
            assertEquals("title", header.getCell(1).getStringCellValue());
            assertEquals("description", header.getCell(2).getStringCellValue());
            assertEquals("createdAt", header.getCell(6).getStringCellValue());
        }
    }

    // Tests that note values are written into the first data row.
    @Test
    void exportNotesWritesNoteValues() throws Exception {

        when(noteRepository.findAllByUser_Id(1L))
                .thenReturn(List.of(note(7L, "Study Java", "Learn Spring", false, false, false)));

        byte[] bytes = service.exportNotes(1L);

        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            Sheet sheet = workbook.getSheetAt(0);
            Row row = sheet.getRow(1);

            assertEquals(7, (long) row.getCell(0).getNumericCellValue());
            assertEquals("Study Java", row.getCell(1).getStringCellValue());
            assertEquals("Learn Spring", row.getCell(2).getStringCellValue());
            assertEquals(1, sheet.getLastRowNum());
        }
    }

    // Tests that note status flags are exported as booleans.
    @Test
    void exportNotesWritesStatusFlags() throws Exception {

        when(noteRepository.findAllByUser_Id(1L))
                .thenReturn(List.of(note(8L, "Flagged", "Desc", true, true, true)));

        byte[] bytes = service.exportNotes(1L);

        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            Row row = workbook.getSheetAt(0).getRow(1);

            assertTrue(row.getCell(3).getBooleanCellValue());
            assertTrue(row.getCell(4).getBooleanCellValue());
            assertTrue(row.getCell(5).getBooleanCellValue());
        }
    }

    // Tests that a null description is exported as an empty string.
    @Test
    void exportNotesWritesEmptyDescriptionForNull() throws Exception {

        when(noteRepository.findAllByUser_Id(1L))
                .thenReturn(List.of(note(9L, "No description", null, false, false, false)));

        byte[] bytes = service.exportNotes(1L);

        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            assertEquals("", workbook.getSheetAt(0).getRow(1).getCell(2).getStringCellValue());
        }
    }

    // Tests that an empty note list produces a workbook with only the header.
    @Test
    void exportNotesWithNoNotesProducesHeaderOnly() throws Exception {

        when(noteRepository.findAllByUser_Id(1L)).thenReturn(List.of());

        byte[] bytes = service.exportNotes(1L);

        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            assertEquals(0, workbook.getSheetAt(0).getLastRowNum());
        }
    }
}
