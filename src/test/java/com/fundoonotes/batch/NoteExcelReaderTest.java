package com.fundoonotes.batch;

import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Excel Reader - Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the XLSX note reader used by the Spring Batch import job.
 * Verifies header skipping, column mapping, boolean parsing, end-of-file
 * handling, and failure behavior for malformed workbooks.
 */

class NoteExcelReaderTest {

    // Writes a workbook to a temporary .xlsx file and returns its path.
    private Path writeWorkbook(String prefix, WorkbookWriter writer)
            throws Exception {

        Path file = Files.createTempFile(prefix, ".xlsx");

        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            writer.write(workbook);
            try (var output = Files.newOutputStream(file)) {
                workbook.write(output);
            }
        }

        return file;
    }

    // Builds a workbook with a header row and a single note row.
    private Path singleRowWorkbook(String prefix, String... values)
            throws Exception {

        return writeWorkbook(prefix, workbook -> {

            var sheet = workbook.createSheet("Notes");

            var header = sheet.createRow(0);
            header.createCell(0).setCellValue("userId");
            header.createCell(1).setCellValue("title");
            header.createCell(2).setCellValue("description");
            header.createCell(3).setCellValue("pinned");
            header.createCell(4).setCellValue("archived");
            header.createCell(5).setCellValue("trashed");

            var row = sheet.createRow(1);
            for (int i = 0; i < values.length; i++) {
                row.createCell(i).setCellValue(values[i]);
            }
        });
    }

    // Tests that every supported column is mapped into the row object.
    @Test
    void readsAllMappedColumns() throws Exception {

        Path file = singleRowWorkbook(
                "fundoo-notes-columns-",
                "7", "Imported note", "Imported description",
                "true", "false", "true");

        try {
            NoteExcelRow row = new NoteExcelReader(file.toString()).read();

            assertEquals(7L, row.getUserId());
            assertEquals("Imported note", row.getTitle());
            assertEquals("Imported description", row.getDescription());
            assertEquals(true, row.isPinned());
            assertEquals(false, row.isArchived());
            assertEquals(true, row.isTrashed());
        } finally {
            Files.deleteIfExists(file);
        }
    }

    // Tests that the header row is skipped and not returned as data.
    @Test
    void skipsHeaderRow() throws Exception {

        Path file = writeWorkbook("fundoo-notes-header-", workbook -> {

            var sheet = workbook.createSheet("Notes");
            sheet.createRow(0).createCell(1).setCellValue("title");
            sheet.createRow(1).createCell(1).setCellValue("Only data row");
        });

        try {
            NoteExcelRow row = new NoteExcelReader(file.toString()).read();

            assertEquals("Only data row", row.getTitle());
        } finally {
            Files.deleteIfExists(file);
        }
    }

    // Tests that the reader returns null after the last data row.
    @Test
    void returnsNullAfterLastRow() throws Exception {

        Path file = singleRowWorkbook(
                "fundoo-notes-eof-",
                "1", "Last row", "", "false", "false", "false");

        try {
            NoteExcelReader reader = new NoteExcelReader(file.toString());

            assertNotNull(reader.read());
            assertNull(reader.read());
        } finally {
            Files.deleteIfExists(file);
        }
    }

    // Tests that a non-numeric user id is converted to null.
    @Test
    void invalidUserIdBecomesNull() throws Exception {

        Path file = singleRowWorkbook(
                "fundoo-notes-invalid-id-",
                "not-a-number", "Title", "", "false", "false", "false");

        try {
            NoteExcelRow row = new NoteExcelReader(file.toString()).read();

            assertNull(row.getUserId());
        } finally {
            Files.deleteIfExists(file);
        }
    }

    // Tests that an unsupported boolean value is rejected.
    @Test
    void rejectsInvalidBooleanValue() throws Exception {

        Path file = singleRowWorkbook(
                "fundoo-notes-invalid-boolean-",
                "1", "Title", "", "maybe", "false", "false");

        try {
            NoteExcelReader reader = new NoteExcelReader(file.toString());

            assertThrows(IllegalArgumentException.class, reader::read);
        } finally {
            Files.deleteIfExists(file);
        }
    }

    // Tests that blank optional boolean cells default to false.
    @Test
    void blankBooleanCellsDefaultToFalse() throws Exception {

        Path file = writeWorkbook("fundoo-notes-blank-flags-", workbook -> {

            var sheet = workbook.createSheet("Notes");
            sheet.createRow(0).createCell(1).setCellValue("title");
            sheet.createRow(1).createCell(1).setCellValue("Flags default");
        });

        try {
            NoteExcelRow row = new NoteExcelReader(file.toString()).read();

            assertFalse(row.isPinned());
            assertFalse(row.isArchived());
            assertFalse(row.isTrashed());
        } finally {
            Files.deleteIfExists(file);
        }
    }

    // Tests that missing cells are read as empty strings.
    @Test
    void missingCellsBecomeEmptyStrings() throws Exception {

        Path file = writeWorkbook("fundoo-notes-missing-cells-", workbook -> {

            var sheet = workbook.createSheet("Notes");
            sheet.createRow(0).createCell(1).setCellValue("title");
            sheet.createRow(1).createCell(1).setCellValue("Only title");
        });

        try {
            NoteExcelRow row = new NoteExcelReader(file.toString()).read();

            assertEquals("", row.getDescription());
        } finally {
            Files.deleteIfExists(file);
        }
    }

    // Tests that a missing input file fails when the reader starts.
    @Test
    void throwsForMissingInputFile() {

        NoteExcelReader reader = new NoteExcelReader(
                "missing-fundoo-notes-" + System.nanoTime() + ".xlsx");

        assertThrows(Exception.class, reader::read);
    }

    // Tests that legacy .xls content is rejected despite the file extension.
    @Test
    void rejectsLegacyWorkbookContent() throws Exception {

        Path file = Files.createTempFile("fundoo-notes-legacy-", ".xlsx");

        try (HSSFWorkbook workbook = new HSSFWorkbook()) {
            workbook.createSheet("Notes").createRow(0).createCell(1)
                    .setCellValue("Legacy title");

            try (var output = Files.newOutputStream(file)) {
                workbook.write(output);
            }
        }

        try {
            NoteExcelReader reader = new NoteExcelReader(file.toString());

            IllegalArgumentException exception = assertThrows(
                    IllegalArgumentException.class, reader::read);

            assertEquals("Only .xlsx workbook content is supported",
                    exception.getMessage());
        } finally {
            Files.deleteIfExists(file);
        }
    }

    // Tests that closing a reader is safe before any row is read.
    @Test
    void closeIsSafeBeforeReading() {

        NoteExcelReader reader = new NoteExcelReader("unused.xlsx");

        assertDoesNotThrow(reader::close);
    }

    // Tests that malformed workbook content is rejected.
    @Test
    void throwsForMalformedWorkbook() throws Exception {

        Path file = Files.createTempFile("fundoo-notes-malformed-", ".xlsx");
        Files.writeString(file, "not an Excel workbook");

        NoteExcelReader reader = new NoteExcelReader(file.toString());

        assertThrows(Exception.class, reader::read);

        // The reader keeps the failed input stream open, so the temporary file
        // is left for the operating system to reclaim after the JVM exits.
    }

    // Functional interface used to populate a workbook.
    @FunctionalInterface
    private interface WorkbookWriter {
        void write(XSSFWorkbook workbook) throws Exception;
    }
}
