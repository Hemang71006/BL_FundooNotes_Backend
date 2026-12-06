package com.fundoonotes.batch;

import com.fundoonotes.repository.NoteRepository;

import jakarta.persistence.EntityManager;

import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import org.junit.jupiter.api.Test;

import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.listener.JobExecutionListener;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.cache.CacheManager;
import org.springframework.transaction.PlatformTransactionManager;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Spring Batch Configuration - Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the Spring Batch configuration that wires the Excel import job.
 * Verifies reader, processor, and listener beans together with the job and
 * step names and temporary import file cleanup.
 */

class BatchConfigTest {

    // Configuration under test.
    private final BatchConfig batchConfig = new BatchConfig();

    // Mock job repository required by the batch builders.
    private final JobRepository jobRepository = mock(JobRepository.class);

    // Mock transaction manager required by the step builder.
    private final PlatformTransactionManager transactionManager =
            mock(PlatformTransactionManager.class);

    // Mock import file cleanup listener used by the job builder.
    private final JobExecutionListener cleanupListener =
            mock(JobExecutionListener.class);

    // Writes a small valid workbook and returns its path.
    private Path createWorkbook() throws Exception {

        Path file = Files.createTempFile("fundoo-batch-config-", ".xlsx");

        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            var sheet = workbook.createSheet("Notes");
            sheet.createRow(0).createCell(1).setCellValue("title");
            sheet.createRow(1).createCell(1).setCellValue("Configured row");

            try (var output = Files.newOutputStream(file)) {
                workbook.write(output);
            }
        }

        return file;
    }

    // Tests that the reader bean is created for the supplied job path.
    @Test
    void readerBeanReadsConfiguredFilePath() throws Exception {

        Path file = createWorkbook();

        try {
            NoteExcelReader reader =
                    batchConfig.noteExcelReader(file.toString());

            assertNotNull(reader);
            assertEquals("Configured row", reader.read().getTitle());
        } finally {
            Files.deleteIfExists(file);
        }
    }

    // Tests that a new reader instance is created on every call.
    @Test
    void readerBeanCreatesNewInstances() {

        NoteExcelReader first = batchConfig.noteExcelReader("first.xlsx");
        NoteExcelReader second = batchConfig.noteExcelReader("second.xlsx");

        assertNotSame(first, second);
    }

    // Tests that the processor bean is bound to the authenticated user.
    @Test
    void processorBeanUsesAuthenticatedUser() {

        NoteItemProcessor processor =
                batchConfig.noteItemProcessor(mock(EntityManager.class), 7L);

        assertNotNull(processor);
    }

    // Tests that the import step uses the configured step name.
    @Test
    void importStepUsesConfiguredName() {

        NoteExcelReader reader = batchConfig.noteExcelReader("notes.xlsx");
        NoteItemProcessor processor =
                new NoteItemProcessor(mock(EntityManager.class), 7L);
        NoteItemWriter writer =
                new NoteItemWriter(
                        mock(NoteRepository.class), mock(CacheManager.class));

        Step step = batchConfig.importNotesStep(
                jobRepository, transactionManager, reader, processor, writer);

        assertNotNull(step);
        assertEquals("importNotesStep", step.getName());
    }

    // Tests that the import job uses the configured job name.
    @Test
    void importJobUsesConfiguredName() {

        Step step = mock(Step.class);

        Job job = batchConfig.importNotesJob(
                jobRepository, step, cleanupListener);

        assertNotNull(job);
        assertEquals("importNotesJob", job.getName());
    }

    // Tests that separate job instances are built for separate steps.
    @Test
    void importJobCreatesDistinctInstances() {

        Step firstStep = mock(Step.class);
        Step secondStep = mock(Step.class);

        Job first = batchConfig.importNotesJob(
                jobRepository, firstStep, cleanupListener);
        Job second = batchConfig.importNotesJob(
                jobRepository, secondStep, cleanupListener);

        assertNotSame(first, second);
    }

    // Tests that the cleanup listener deletes the temporary import file.
    @Test
    void cleanupListenerDeletesTemporaryImportFile() throws Exception {

        Path file = Files.createTempFile("fundoo-batch-cleanup-", ".xlsx");

        JobParameters parameters = new JobParametersBuilder()
                .addString("filePath", file.toString())
                .toJobParameters();

        JobExecution execution = mock(JobExecution.class);
        when(execution.getJobParameters()).thenReturn(parameters);

        batchConfig.deleteImportFileAfterJob().afterJob(execution);

        assertFalse(Files.exists(file));
    }

    // Tests that the cleanup listener ignores executions without a file path.
    @Test
    void cleanupListenerIgnoresMissingFilePath() {

        JobParameters parameters = new JobParametersBuilder()
                .addLong("timestamp", 1L)
                .toJobParameters();

        JobExecution execution = mock(JobExecution.class);
        when(execution.getJobParameters()).thenReturn(parameters);

        assertDoesNotThrow(
                () -> batchConfig.deleteImportFileAfterJob().afterJob(execution));
    }
}
