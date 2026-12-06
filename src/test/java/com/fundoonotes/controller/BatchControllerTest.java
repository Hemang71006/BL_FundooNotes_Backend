package com.fundoonotes.controller;

import com.fundoonotes.batch.ExcelUploadValidator;
import com.fundoonotes.entity.User;
import com.fundoonotes.repository.UserRepository;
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
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.batch.core.repository.JobRepository;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;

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
 * Tests the owner-scoped batch REST endpoints without starting a real batch
 * job. Verifies upload validation, authenticated user propagation, job status
 * access control, and the downloadable Excel export response.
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

    // Mock repository used to resolve the authenticated user id.
    @Mock
    private UserRepository userRepository;

    // Mock upload validator that inspects the workbook container.
    @Mock
    private ExcelUploadValidator excelUploadValidator;

    // Controller under test.
    private BatchController controller;

    // Creates the controller with the mocked dependencies.
    @BeforeEach
    void setUp() {

        controller = new BatchController(
                jobOperator, jobRepository, importNotesJob,
                noteExcelService, userRepository, excelUploadValidator);
    }

    // Builds an authenticated principal.
    private UserDetails userDetails() {

        return org.springframework.security.core.userdetails.User
                .withUsername("hemang@example.com")
                .password("password")
                .authorities(List.of())
                .build();
    }

    // Stubs the repository so the authenticated principal maps to user 7.
    private void stubAuthenticatedUser() {

        User user = new User();
        user.setId(7L);

        when(userRepository.findByEmail("hemang@example.com"))
                .thenReturn(Optional.of(user));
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

        stubAuthenticatedUser();

        ResponseEntity<?> response = controller.importNotes(
                upload("notes.xlsx", new byte[0]), userDetails());

        assertEquals(400, response.getStatusCode().value());
        assertEquals(Map.of("message", "Please upload an Excel file"),
                response.getBody());
        verifyNoInteractions(jobOperator);
    }

    // Tests that a file with a non-xlsx extension is rejected.
    @Test
    void importRejectsNonXlsxFile() throws Exception {

        stubAuthenticatedUser();

        ResponseEntity<?> response = controller.importNotes(
                upload("notes.csv", new byte[]{1}), userDetails());

        assertEquals(400, response.getStatusCode().value());
        assertEquals(Map.of("message", "Only .xlsx files are supported"),
                response.getBody());
        verifyNoInteractions(jobOperator);
    }

    // Tests that a file without an original filename is rejected.
    @Test
    void importRejectsMissingFilename() throws Exception {

        stubAuthenticatedUser();

        ResponseEntity<?> response = controller.importNotes(
                upload(null, new byte[]{1}), userDetails());

        assertEquals(400, response.getStatusCode().value());
        verifyNoInteractions(jobOperator);
    }

    // Tests that a file larger than one mebibyte is rejected.
    @Test
    void importRejectsOversizedFile() throws Exception {

        stubAuthenticatedUser();

        ResponseEntity<?> response = controller.importNotes(
                upload("notes.xlsx", new byte[1_048_577]), userDetails());

        assertEquals(HttpStatus.PAYLOAD_TOO_LARGE.value(),
                response.getStatusCode().value());
        assertEquals(Map.of("message", "Excel files must not exceed 1 MiB"),
                response.getBody());
        verifyNoInteractions(jobOperator);
    }

    // Tests that a valid upload starts the job for the authenticated owner.
    @Test
    void importStartsJobForAuthenticatedUser() throws Exception {

        stubAuthenticatedUser();
        when(excelUploadValidator.isValidXlsx(any(Path.class))).thenReturn(true);

        JobExecution execution = mock(JobExecution.class);

        when(execution.getId()).thenReturn(42L);
        when(execution.getStatus()).thenReturn(BatchStatus.STARTING);
        when(jobOperator.start(eq(importNotesJob), any(JobParameters.class)))
                .thenReturn(execution);

        ResponseEntity<?> response = controller.importNotes(
                upload("notes.xlsx", new byte[]{1}), userDetails());

        assertEquals(202, response.getStatusCode().value());

        @SuppressWarnings("unchecked")
        Map<String, Object> body = (Map<String, Object>) response.getBody();

        assertEquals("Excel import job started", body.get("message"));
        assertEquals(42L, body.get("jobExecutionId"));
        assertEquals("STARTING", body.get("status"));

        ArgumentCaptor<JobParameters> captor =
                ArgumentCaptor.forClass(JobParameters.class);

        verify(jobOperator).start(eq(importNotesJob), captor.capture());

        assertEquals(7L, captor.getValue().getLong("userId"));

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

    // Tests that a file failing the XLSX container check is rejected.
    @Test
    void importRejectsInvalidWorkbookContent() throws Exception {

        stubAuthenticatedUser();
        when(excelUploadValidator.isValidXlsx(any(Path.class))).thenReturn(false);

        ResponseEntity<?> response = controller.importNotes(
                upload("notes.xlsx", new byte[]{1, 2, 3}), userDetails());

        assertEquals(400, response.getStatusCode().value());
        assertEquals(Map.of("message", "Invalid XLSX workbook"),
                response.getBody());
        verifyNoInteractions(jobOperator);
    }

    // Tests that an import without an authenticated principal is rejected.
    @Test
    void importRejectsMissingPrincipal() {

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> controller.importNotes(
                        upload("notes.xlsx", new byte[]{1}), null));

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
        verifyNoInteractions(jobOperator);
    }

    // Tests that an import for an unknown authenticated user is rejected.
    @Test
    void importRejectsUnknownAuthenticatedUser() {

        when(userRepository.findByEmail("hemang@example.com"))
                .thenReturn(Optional.empty());

        assertThrows(ResponseStatusException.class,
                () -> controller.importNotes(
                        upload("notes.xlsx", new byte[]{1}), userDetails()));

        verifyNoInteractions(jobOperator);
    }

    // Tests that an unknown execution id returns HTTP 404.
    @Test
    void statusReturnsNotFoundForUnknownExecution() {

        when(jobRepository.getJobExecution(99L)).thenReturn(null);

        ResponseEntity<?> response =
                controller.getJobStatus(99L, userDetails());

        assertEquals(404, response.getStatusCode().value());
        assertNull(response.getBody());
        verifyNoInteractions(userRepository);
    }

    // Tests that an owner can read the status of their execution.
    @Test
    void statusReturnsExecutionDetailsForOwner() {

        stubAuthenticatedUser();

        JobExecution execution = mock(JobExecution.class);
        JobParameters parameters = new JobParametersBuilder()
                .addLong("userId", 7L)
                .toJobParameters();

        when(execution.getId()).thenReturn(12L);
        when(execution.getStatus()).thenReturn(BatchStatus.COMPLETED);
        when(execution.getExitStatus()).thenReturn(ExitStatus.COMPLETED);
        when(execution.getJobParameters()).thenReturn(parameters);
        when(jobRepository.getJobExecution(12L)).thenReturn(execution);

        ResponseEntity<?> response =
                controller.getJobStatus(12L, userDetails());

        assertEquals(200, response.getStatusCode().value());

        @SuppressWarnings("unchecked")
        Map<String, Object> body = (Map<String, Object>) response.getBody();

        assertEquals(12L, body.get("jobExecutionId"));
        assertEquals("COMPLETED", body.get("status"));
        assertEquals("COMPLETED", body.get("exitStatus"));
    }

    // Tests that an execution owned by another user is hidden.
    @Test
    void statusHidesExecutionOwnedByAnotherUser() {

        stubAuthenticatedUser();

        JobExecution execution = mock(JobExecution.class);
        JobParameters parameters = new JobParametersBuilder()
                .addLong("userId", 99L)
                .toJobParameters();

        when(execution.getJobParameters()).thenReturn(parameters);
        when(jobRepository.getJobExecution(12L)).thenReturn(execution);

        ResponseEntity<?> response =
                controller.getJobStatus(12L, userDetails());

        assertEquals(404, response.getStatusCode().value());
    }

    // Tests that status lookup without a principal is rejected.
    @Test
    void statusRejectsMissingPrincipal() {

        JobExecution execution = mock(JobExecution.class);
        when(jobRepository.getJobExecution(12L)).thenReturn(execution);

        assertThrows(ResponseStatusException.class,
                () -> controller.getJobStatus(12L, null));

        verify(execution, never()).getJobParameters();
        verifyNoInteractions(userRepository);
    }

    // Tests that exporting returns the Excel file as an attachment.
    @Test
    void exportReturnsExcelAttachment() throws Exception {

        stubAuthenticatedUser();

        byte[] excelBytes = new byte[]{1, 2, 3};

        when(noteExcelService.exportNotes(7L)).thenReturn(excelBytes);

        ResponseEntity<byte[]> response =
                controller.exportNotes(null, userDetails());

        assertEquals(200, response.getStatusCode().value());
        assertArrayEquals(excelBytes, response.getBody());
        assertEquals("attachment; filename=fundoo-notes.xlsx",
                response.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION));
        assertEquals(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                response.getHeaders().getContentType().toString());

        verify(noteExcelService).exportNotes(7L);
    }

    // Tests that exporting another user's notes by path is rejected.
    @Test
    void exportRejectsMismatchedUserId() throws Exception {

        stubAuthenticatedUser();

        ResponseEntity<byte[]> response =
                controller.exportNotes(99L, userDetails());

        assertEquals(404, response.getStatusCode().value());
        verifyNoInteractions(noteExcelService);
    }

    // Tests that exporting without a principal is rejected.
    @Test
    void exportRejectsMissingPrincipal() {

        assertThrows(ResponseStatusException.class,
                () -> controller.exportNotes(null, null));

        verifyNoInteractions(noteExcelService);
    }
}
