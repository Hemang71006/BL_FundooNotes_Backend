package com.fundoonotes.config;

import com.fundoonotes.entity.ReminderStatus;
import com.fundoonotes.repository.ReminderRepository;
import com.fundoonotes.service.impl.ReminderClaimService;
import com.fundoonotes.service.impl.ReminderProcessor;
import com.fundoonotes.util.ReminderTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Reminder Integration - Recovery Scheduler Tests
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the scheduled recovery poll that makes MySQL the durable schedule.
 * Verifies retry cleanup, due-reminder lookup bounds, and per-reminder
 * processor dispatch after broker or server restarts.
 */

@ExtendWith(MockitoExtension.class)
class ReminderRecoverySchedulerTest {

    // Mock reminder repository used for due-reminder lookup.
    @Mock
    private ReminderRepository reminderRepository;

    // Mock claim service used to fail exhausted retries.
    @Mock
    private ReminderClaimService reminderClaimService;

    // Mock processor that performs delivery for each due reminder.
    @Mock
    private ReminderProcessor reminderProcessor;

    // Scheduler under test.
    private ReminderRecoveryScheduler scheduler;

    // Builds the scheduler with the mocked collaborators.
    @BeforeEach
    void setUp() {

        scheduler = new ReminderRecoveryScheduler(
                reminderRepository, reminderClaimService, reminderProcessor);
    }

    // Captures the pageable used for the due-reminder lookup.
    private Pageable capturePageable() {

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);

        verify(reminderRepository).findDueReminderIds(
                any(LocalDateTime.class),
                any(LocalDateTime.class),
                eq(ReminderClaimService.MAX_ATTEMPTS),
                eq(ReminderStatus.PENDING),
                eq(ReminderStatus.PROCESSING),
                captor.capture());

        return captor.getValue();
    }

    // Tests that exhausted retries are failed before the lookup.
    @Test
    void failsExhaustedRemindersBeforePolling() {

        when(reminderRepository.findDueReminderIds(
                any(), any(), anyInt(), any(), any(), any()))
                .thenReturn(List.of());

        scheduler.processDueReminders();

        verify(reminderClaimService).failExhaustedReminders();
    }

    // Tests that due reminders are looked up with the configured batch size.
    @Test
    void looksUpDueRemindersInConfiguredBatches() {

        when(reminderRepository.findDueReminderIds(
                any(), any(), anyInt(), any(), any(), any()))
                .thenReturn(List.of());

        scheduler.processDueReminders();

        Pageable pageable = capturePageable();

        assertEquals(0, pageable.getPageNumber());
        assertEquals(100, pageable.getPageSize());
    }

    // Tests that the lookup uses the retry limit and active statuses.
    @Test
    void usesRetryLimitAndActiveStatuses() {

        when(reminderRepository.findDueReminderIds(
                any(), any(), anyInt(), any(), any(), any()))
                .thenReturn(List.of());

        scheduler.processDueReminders();

        verify(reminderRepository).findDueReminderIds(
                any(LocalDateTime.class),
                any(LocalDateTime.class),
                eq(ReminderClaimService.MAX_ATTEMPTS),
                eq(ReminderStatus.PENDING),
                eq(ReminderStatus.PROCESSING),
                any(Pageable.class));
    }

    // Tests that the processing lease is subtracted from the current time.
    @Test
    void usesProcessingLeaseForExpiredClaims() {

        when(reminderRepository.findDueReminderIds(
                any(), any(), anyInt(), any(), any(), any()))
                .thenReturn(List.of());

        scheduler.processDueReminders();

        ArgumentCaptor<LocalDateTime> nowCaptor =
                ArgumentCaptor.forClass(LocalDateTime.class);
        ArgumentCaptor<LocalDateTime> beforeCaptor =
                ArgumentCaptor.forClass(LocalDateTime.class);

        verify(reminderRepository).findDueReminderIds(
                nowCaptor.capture(),
                beforeCaptor.capture(),
                eq(ReminderClaimService.MAX_ATTEMPTS),
                eq(ReminderStatus.PENDING),
                eq(ReminderStatus.PROCESSING),
                any(Pageable.class));

        assertEquals(
                ReminderClaimService.PROCESSING_LEASE_MINUTES,
                java.time.Duration.between(
                        beforeCaptor.getValue(), nowCaptor.getValue()).toMinutes());
    }

    // Tests that every due reminder is processed exactly once.
    @Test
    void processesEveryDueReminder() {

        when(reminderRepository.findDueReminderIds(
                any(), any(), anyInt(), any(), any(), any()))
                .thenReturn(List.of(31L, 32L, 33L));

        scheduler.processDueReminders();

        verify(reminderProcessor).processReminder(31L);
        verify(reminderProcessor).processReminder(32L);
        verify(reminderProcessor).processReminder(33L);
        verifyNoMoreInteractions(reminderProcessor);
    }

    // Tests that an empty poll performs no delivery work.
    @Test
    void doesNothingWhenNoRemindersAreDue() {

        when(reminderRepository.findDueReminderIds(
                any(), any(), anyInt(), any(), any(), any()))
                .thenReturn(List.of());

        scheduler.processDueReminders();

        verifyNoInteractions(reminderProcessor);
    }

    // Tests that the poll is driven by the Kolkata clock.
    @Test
    void usesKolkataClockForPolling() {

        when(reminderRepository.findDueReminderIds(
                any(), any(), anyInt(), any(), any(), any()))
                .thenReturn(List.of());

        LocalDateTime before = ReminderTime.now();
        scheduler.processDueReminders();
        LocalDateTime after = ReminderTime.now();

        ArgumentCaptor<LocalDateTime> nowCaptor =
                ArgumentCaptor.forClass(LocalDateTime.class);

        verify(reminderRepository).findDueReminderIds(
                nowCaptor.capture(),
                any(),
                anyInt(),
                any(),
                any(),
                any());

        assertFalse(nowCaptor.getValue().isBefore(before.minusSeconds(5)));
        assertFalse(nowCaptor.getValue().isAfter(after.plusSeconds(5)));
    }
}
