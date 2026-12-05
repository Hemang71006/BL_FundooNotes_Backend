package com.fundoonotes.config;

import com.fundoonotes.entity.Reminder;
import com.fundoonotes.entity.ReminderStatus;
import com.fundoonotes.repository.ReminderRepository;
import com.fundoonotes.service.impl.ReminderClaimService;
import com.fundoonotes.service.impl.ReminderProcessor;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.data.domain.PageRequest;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Reminder Integration - Recovery Scheduler Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the polling scheduler that recovers due reminders.
 * Verifies exhausted retries are failed, due reminders are claimed and
 * processed, and empty polls do no delivery work.
 */

@ExtendWith(MockitoExtension.class)
class ReminderRecoverySchedulerTest {

    // Mock reminder repository used to read due reminder ids.
    @Mock
    private ReminderRepository reminderRepository;

    // Mock claim service used to fail exhausted reminders.
    @Mock
    private ReminderClaimService reminderClaimService;

    // Mock processor used to deliver individual reminders.
    @Mock
    private ReminderProcessor reminderProcessor;

    // Scheduler under test.
    private ReminderRecoveryScheduler scheduler;

    // Creates the scheduler with mocked collaborators.
    @BeforeEach
    void setUp() {

        scheduler = new ReminderRecoveryScheduler(
                reminderRepository,
                reminderClaimService,
                reminderProcessor
        );
    }

    // Stubs the due reminder lookup with the supplied ids.
    private void givenDueReminders(Long... ids) {

        when(reminderRepository.findDueReminderIds(
                any(LocalDateTime.class),
                any(LocalDateTime.class),
                eq(ReminderClaimService.MAX_ATTEMPTS),
                eq(ReminderStatus.PENDING),
                eq(ReminderStatus.PROCESSING),
                any(PageRequest.class)
        )).thenReturn(List.of(ids));
    }

    // Tests that exhausted reminders are failed on every poll.
    @Test
    void processDueRemindersFailsExhaustedReminders() {

        givenDueReminders();

        scheduler.processDueReminders();

        verify(reminderClaimService).failExhaustedReminders();
    }

    // Tests that each due reminder id is processed.
    @Test
    void processDueRemindersProcessesEachDueReminder() {

        givenDueReminders(11L, 12L, 13L);

        scheduler.processDueReminders();

        verify(reminderProcessor).processReminder(11L);
        verify(reminderProcessor).processReminder(12L);
        verify(reminderProcessor).processReminder(13L);
    }

    // Tests that no reminder is processed when none are due.
    @Test
    void processDueRemindersDoesNothingWhenNoRemindersAreDue() {

        givenDueReminders();

        scheduler.processDueReminders();

        verifyNoInteractions(reminderProcessor);
    }

    // Tests that due reminders are queried with the lease and attempt limits.
    @Test
    void processDueRemindersUsesBoundedQuery() {

        givenDueReminders();

        scheduler.processDueReminders();

        ArgumentCaptor<LocalDateTime> nowCaptor =
                ArgumentCaptor.forClass(LocalDateTime.class);
        ArgumentCaptor<PageRequest> pageCaptor =
                ArgumentCaptor.forClass(PageRequest.class);

        verify(reminderRepository).findDueReminderIds(
                nowCaptor.capture(),
                any(LocalDateTime.class),
                eq(ReminderClaimService.MAX_ATTEMPTS),
                eq(ReminderStatus.PENDING),
                eq(ReminderStatus.PROCESSING),
                pageCaptor.capture()
        );

        assertNotNull(nowCaptor.getValue());
        assertEquals(0, pageCaptor.getValue().getPageNumber());
        assertEquals(100, pageCaptor.getValue().getPageSize());
    }

    // Tests that a second poll processes the newly due reminders again.
    @Test
    void processDueRemindersHandlesRepeatedPolls() {

        givenDueReminders(21L);

        scheduler.processDueReminders();
        scheduler.processDueReminders();

        verify(reminderProcessor, times(2)).processReminder(21L);
        verify(reminderClaimService, times(2)).failExhaustedReminders();
    }

    // Tests that the scheduler processes a reminder with a non-null id.
    @Test
    void processDueRemindersPassesNonNullIds() {

        givenDueReminders(31L);

        scheduler.processDueReminders();

        ArgumentCaptor<Long> captor = ArgumentCaptor.forClass(Long.class);
        verify(reminderProcessor).processReminder(captor.capture());

        assertNotNull(captor.getValue());
        assertEquals(31L, captor.getValue());
    }
}
