package com.fundoonotes.controller;

import com.fundoonotes.service.NoteExcelService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.ExitStatus;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.batch.core.repository.JobRepository;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Batch REST Controller - Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the batch REST endpoints without starting a real Spring Batch job.
 * Verifies upload validation, job start wiring, status lookups, and the
 * downloadable Excel export response.
 */

@ExtendWith(MockitoExtension.class)
class BatchControllerTest {

    // Mock batch job operator used to start imports.
    @Mock
    private JobOperator jobOperator;

    // Mock batch repository used to look up executions.
    @Mock
    private JobRepository jobRepository;

    // Mock import job bean.
    @Mock
    private Job importNotesJob;

    // Mock Excel export service.
    @Mock
    private NoteExcelService noteExcelService;

    // Controller under test.
    private BatchController controller;

    // Creates the controller with the mocked dependencies.
    @BeforeEach
    void setUp() {

        controller = new BatchController(
                jobOperator, jobRepository, importNotesJob, noteExcelService);
    }

    // Builds an uploaded spreadsheet file.
    private MockMultipartFile upload(String filename, byte[] content) {

        return new MockMultipartFile(
                "file",
                filename,
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                content);
    }

    // Tests that an empty upload is rejected before the job starts.
    @Test
    void importRejectsEmptyFile() throws Exception {

        ResponseEntity<?> response =
                controller.importNotes(upload("notes.xlsx", new byte[0]));

        assertEquals(400, response.getStatusCode().value());
        assertEquals(Map.of("message", "Please upload an Excel file"),
                response.getBody());
        verifyNoInteractions(jobOperator);
    }

    // Tests that a file with a non-xlsx extension is rejected.
    @Test
    void importRejectsNonXlsxFile() throws Exception {

        ResponseEntity<?> response =
                controller.importNotes(upload("notes.csv", new byte[]{1}));

        assertEquals(400, response.getStatusCode().value());
        assertEquals(Map.of("message", "Only .xlsx files are supported"),
                response.getBody());
        verifyNoInteractions(jobOperator);
    }

    // Tests that a file without an original filename is rejected.
    @Test
    void importRejectsMissingFilename() throws Exception {

        ResponseEntity<?> response =
                controller.importNotes(upload(null, new byte[]{1}));

        assertEquals(400, response.getStatusCode().value());
        verifyNoInteractions(jobOperator);
    }

    // Tests that a valid upload starts the job and returns HTTP 202.
    @Test
    void importStartsJobAndReturnsAccepted() throws Exception {

        JobExecution execution = mock(JobExecution.class);

        when(execution.getId()).thenReturn(42L);
        when(execution.getStatus()).thenReturn(BatchStatus.STARTING);
        when(jobOperator.start(eq(importNotesJob), any(JobParameters.class)))
                .thenReturn(execution);

        ResponseEntity<?> response =
                controller.importNotes(upload("notes.xlsx", new byte[]{1}));

        assertEquals(202, response.getStatusCode().value());

        @SuppressWarnings("unchecked")
        Map<String, Object> body = (Map<String, Object>) response.getBody();

        assertEquals("Excel import job started", body.get("message"));
        assertEquals(42L, body.get("jobExecutionId"));
        assertEquals("STARTING", body.get("status"));

        ArgumentCaptor<JobParameters> captor =
                ArgumentCaptor.forClass(JobParameters.class);

        verify(jobOperator).start(eq(importNotesJob), captor.capture());

        Path uploadedFile = Path.of(
                captor.getValue().getString("filePath"));

        try {
            assertTrue(Files.exists(uploadedFile));
            assertTrue(uploadedFile.getFileName().toString()
                    .startsWith("fundoo-notes-"));
            assertTrue(uploadedFile.getFileName().toString()
                    .endsWith(".xlsx"));
        } finally {
            Files.deleteIfExists(uploadedFile);
        }
    }

    // Tests that an unknown execution id returns HTTP 404.
    @Test
    void statusReturnsNotFoundForUnknownExecution() {

        when(jobRepository.getJobExecution(99L)).thenReturn(null);

        ResponseEntity<?> response = controller.getJobStatus(99L);

        assertEquals(404, response.getStatusCode().value());
        assertNull(response.getBody());
    }

    // Tests that a known execution returns its status details.
    @Test
    void statusReturnsExecutionDetails() {

        JobExecution execution = mock(JobExecution.class);

        when(execution.getId()).thenReturn(12L);
        when(execution.getStatus()).thenReturn(BatchStatus.COMPLETED);
        when(execution.getExitStatus())
                .thenReturn(ExitStatus.COMPLETED);
        when(jobRepository.getJobExecution(12L)).thenReturn(execution);

        ResponseEntity<?> response = controller.getJobStatus(12L);

        assertEquals(200, response.getStatusCode().value());

        @SuppressWarnings("unchecked")
        Map<String, Object> body = (Map<String, Object>) response.getBody();

        assertEquals(12L, body.get("jobExecutionId"));
        assertEquals("COMPLETED", body.get("status"));
        assertEquals("COMPLETED", body.get("exitStatus"));
    }

    // Tests that exporting returns the Excel file as an attachment.
    @Test
    void exportReturnsExcelAttachment() throws Exception {

        byte[] excelBytes = new byte[]{1, 2, 3};

        when(noteExcelService.exportNotes(7L)).thenReturn(excelBytes);

        ResponseEntity<byte[]> response = controller.exportNotes(7L);

        assertEquals(200, response.getStatusCode().value());
        assertArrayEquals(excelBytes, response.getBody());
        assertEquals("attachment; filename=fundoo-notes.xlsx",
                response.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION));
        assertEquals(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                response.getHeaders().getContentType().toString());

        verify(noteExcelService).exportNotes(7L);
    }
}
