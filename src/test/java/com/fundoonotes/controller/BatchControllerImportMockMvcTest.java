package com.fundoonotes.controller;

import com.fundoonotes.batch.ExcelUploadValidator;
import com.fundoonotes.config.SecurityConfig;
import com.fundoonotes.entity.User;
import com.fundoonotes.redis.RedisService;
import com.fundoonotes.security.JwtAuthenticationFilter;
import com.fundoonotes.repository.UserRepository;
import com.fundoonotes.security.JwtService;
import com.fundoonotes.service.NoteExcelService;

import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Spring Batch Excel - Upload Slice Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the Excel import endpoint through the MVC slice with real multipart
 * parsing and XLSX validation. Verifies missing/empty/non-Excel uploads,
 * malformed workbook containers, and a successful job launch.
 */

@WebMvcTest(BatchController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, ExcelUploadValidator.class})
@AutoConfigureMockMvc(addFilters = false)
class BatchControllerImportMockMvcTest {

    private static final String XLSX_CONTENT_TYPE =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JobOperator jobOperator;

    @MockitoBean
    private JobRepository jobRepository;

    @MockitoBean(name = "importNotesJob")
    private Job importNotesJob;

    @MockitoBean
    private NoteExcelService noteExcelService;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private RedisService redisService;

    @BeforeEach
    void setUp() throws Exception {
        User user = new User();
        user.setId(7L);
        user.setEmail("owner@example.com");
        when(userRepository.findByEmail("owner@example.com"))
                .thenReturn(Optional.of(user));

        JobExecution execution = mock(JobExecution.class);
        when(execution.getId()).thenReturn(12L);
        when(execution.getStatus()).thenReturn(BatchStatus.STARTING);
        when(jobOperator.start(eq(importNotesJob), any(JobParameters.class)))
                .thenReturn(execution);
    }

    @Test
    @WithMockUser(username = "owner@example.com")
    void missingFilePartReturnsBadRequestWithoutStartingJob() throws Exception {
        mockMvc.perform(multipart("/api/batch/import"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Please upload an Excel file"));

        verify(jobOperator, never()).start(any(), any(JobParameters.class));
    }

    @Test
    @WithMockUser(username = "owner@example.com")
    void nonMultipartRequestReturnsBadRequestWithoutStartingJob() throws Exception {
        mockMvc.perform(post("/api/batch/import")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Please upload an Excel file"));

        verify(jobOperator, never()).start(any(), any(JobParameters.class));
    }

    @Test
    @WithMockUser(username = "owner@example.com")
    void emptyFileReturnsBadRequestWithoutStartingJob() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "notes.xlsx", XLSX_CONTENT_TYPE, new byte[0]);

        mockMvc.perform(multipart("/api/batch/import").file(file))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Please upload an Excel file"));

        verify(jobOperator, never()).start(any(), any(JobParameters.class));
    }

    @Test
    @WithMockUser(username = "owner@example.com")
    void unsupportedExtensionReturnsBadRequestWithoutStartingJob() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "notes.txt", "text/plain", "not excel".getBytes());

        mockMvc.perform(multipart("/api/batch/import").file(file))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Only .xlsx files are supported"));

        verify(jobOperator, never()).start(any(), any(JobParameters.class));
    }

    @Test
    @WithMockUser(username = "owner@example.com")
    void malformedWorkbookReturnsBadRequestWithoutStartingJob() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "notes.xlsx",
                XLSX_CONTENT_TYPE,
                "not an Excel workbook".getBytes(StandardCharsets.UTF_8)
        );

        mockMvc.perform(multipart("/api/batch/import").file(file))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid XLSX workbook"));

        verify(jobOperator, never()).start(any(), any(JobParameters.class));
    }

    @Test
    @WithMockUser(username = "owner@example.com")
    void zipWithoutWorkbookPartReturnsBadRequestWithoutStartingJob() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "notes.xlsx",
                XLSX_CONTENT_TYPE,
                zipWithoutWorkbookPart()
        );

        mockMvc.perform(multipart("/api/batch/import").file(file))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid XLSX workbook"));

        verify(jobOperator, never()).start(any(), any(JobParameters.class));
    }

    @Test
    @WithMockUser(username = "owner@example.com")
    void validWorkbookStartsJobWithUploadedBytes() throws Exception {
        byte[] workbookBytes = validWorkbookBytes();
        MockMultipartFile file = new MockMultipartFile(
                "file", "notes.xlsx", XLSX_CONTENT_TYPE, workbookBytes);

        mockMvc.perform(multipart("/api/batch/import").file(file))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.jobExecutionId").value(12));

        JobParameters parameters = captureParametersAndRemoveTempFile();
        Path uploaded = Path.of(parameters.getString("filePath"));
        assertEquals(7L, parameters.getLong("userId"));
        assertTrue(uploaded.getFileName().toString().startsWith("fundoo-notes-"));
    }

    private JobParameters captureParametersAndRemoveTempFile() throws Exception {
        ArgumentCaptor<JobParameters> captor =
                ArgumentCaptor.forClass(JobParameters.class);
        verify(jobOperator).start(eq(importNotesJob), captor.capture());
        Path uploaded = Path.of(captor.getValue().getString("filePath"));
        Files.deleteIfExists(uploaded);
        return captor.getValue();
    }

    private byte[] zipWithoutWorkbookPart() throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();

        try (ZipOutputStream zip = new ZipOutputStream(output)) {
            zip.putNextEntry(new ZipEntry("[Content_Types].xml"));
            zip.write((
                    "<?xml version=\"1.0\" encoding=\"UTF-8\"?>" +
                    "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">" +
                    "<Default Extension=\"rels\" " +
                    "ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>" +
                    "</Types>"
            ).getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }

        return output.toByteArray();
    }

    private byte[] validWorkbookBytes() throws IOException {
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {

            var sheet = workbook.createSheet("Notes");
            var header = sheet.createRow(0);
            header.createCell(0).setCellValue("Title");
            header.createCell(1).setCellValue("Description");
            var row = sheet.createRow(1);
            row.createCell(0).setCellValue("Imported note");
            row.createCell(1).setCellValue("Imported description");
            workbook.write(output);
            return output.toByteArray();
        }
    }
}
