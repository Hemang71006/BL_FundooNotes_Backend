package com.fundoonotes.batch;

import com.fundoonotes.repository.NoteRepository;

import jakarta.persistence.EntityManager;

import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import org.junit.jupiter.api.Test;

import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.cache.CacheManager;
import org.springframework.transaction.PlatformTransactionManager;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Spring Batch Configuration - Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the Spring Batch configuration that wires the Excel import job.
 * Verifies reader creation for the job parameter path, the step name,
 * the job name, and the ability to build a readable import pipeline.
 */

class BatchConfigTest {

    // Configuration under test.
    private final BatchConfig batchConfig = new BatchConfig();

    // Mock job repository required by the batch builders.
    private final JobRepository jobRepository = mock(JobRepository.class);

    // Mock transaction manager required by the step builder.
    private final PlatformTransactionManager transactionManager =
            mock(PlatformTransactionManager.class);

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

    // Tests that the import step uses the configured step name.
    @Test
    void importStepUsesConfiguredName() {

        NoteExcelReader reader = batchConfig.noteExcelReader("notes.xlsx");
        NoteItemProcessor processor =
                new NoteItemProcessor(mock(EntityManager.class));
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

        Job job = batchConfig.importNotesJob(jobRepository, step);

        assertNotNull(job);
        assertEquals("importNotesJob", job.getName());
    }

    // Tests that separate job instances are built for separate steps.
    @Test
    void importJobCreatesDistinctInstances() {

        Step firstStep = mock(Step.class);
        Step secondStep = mock(Step.class);

        Job first = batchConfig.importNotesJob(jobRepository, firstStep);
        Job second = batchConfig.importNotesJob(jobRepository, secondStep);

        assertNotSame(first, second);
    }
}
