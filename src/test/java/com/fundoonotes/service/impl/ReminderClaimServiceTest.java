package com.fundoonotes.service.impl;

import com.fundoonotes.entity.Note;
import com.fundoonotes.entity.Reminder;
import com.fundoonotes.entity.User;
import com.fundoonotes.repository.NoteRepository;
import com.fundoonotes.repository.ReminderRepository;
import com.fundoonotes.util.ReminderTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Reminder Integration - Reminder Claim Tests
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Verifies atomic reminder claims and note lifecycle checks.
 * Ensures missing or trashed notes never enter the delivery flow and that
 * exhausted retries are closed out in bulk.
 */

@ExtendWith(MockitoExtension.class)
class ReminderClaimServiceTest {

    // Mock reminder repository used for claims.
    @Mock
    private ReminderRepository reminderRepository;

    // Mock note repository used for ownership and lifecycle checks.
    @Mock
    private NoteRepository noteRepository;

    // Service under test.
    private ReminderClaimService service;

    // Reminder fixture used by the claim tests.
    private Reminder reminder;

    // Owned note fixture used by the claim tests.
    private Note note;

    // Builds the service and its shared fixtures.
    @BeforeEach
    void setUp() {

        service = new ReminderClaimService(reminderRepository, noteRepository);

        User user = new User();
        user.setId(8L);

        note = new Note();
        note.setId(12L);
        note.setUser(user);

        reminder = new Reminder();
        reminder.setId(21L);
        reminder.setUser(user);
        reminder.setNote(note);
    }

    // Stubs a reminder claim that succeeds.
    private void stubSuccessfulClaim() {

        when(reminderRepository.findById(21L)).thenReturn(Optional.of(reminder));
        when(noteRepository.findByIdAndUser_IdForUpdate(12L, 8L))
                .thenReturn(Optional.of(note));
        when(reminderRepository.claimDueReminder(
                eq(21L),
                any(LocalDateTime.class),
                any(LocalDateTime.class),
                eq(ReminderClaimService.MAX_ATTEMPTS),
                any(),
                any(),
                anyString()
        )).thenReturn(1);
    }

    // Tests that a claim token is returned only for an owned active note.
    @Test
    void claimsReminderOnlyAfterLockingItsOwnedActiveNote() {

        stubSuccessfulClaim();

        Optional<String> claimToken = service.claimReminder(21L);
        assertTrue(claimToken.isPresent());

        ArgumentCaptor<String> tokenCaptor = ArgumentCaptor.forClass(String.class);
        verify(reminderRepository).claimDueReminder(
                eq(21L),
                any(LocalDateTime.class),
                any(LocalDateTime.class),
                eq(ReminderClaimService.MAX_ATTEMPTS),
                any(),
                any(),
                tokenCaptor.capture()
        );
        assertEquals(claimToken.orElseThrow(), tokenCaptor.getValue());
    }

    // Tests that the claim token is a UUID-shaped fencing value.
    @Test
    void claimTokenIsUuidShaped() {

        stubSuccessfulClaim();

        String token = service.claimReminder(21L).orElseThrow();

        assertEquals(36, token.length());
        assertEquals(4, token.chars().filter(character -> character == '-').count());
    }

    // Tests that trashed notes cancel the reminder instead of claiming it.
    @Test
    void cancelsInsteadOfClaimingReminderForTrashedNote() {

        note.setTrashed(true);
        when(reminderRepository.findById(21L)).thenReturn(Optional.of(reminder));
        when(noteRepository.findByIdAndUser_IdForUpdate(12L, 8L))
                .thenReturn(Optional.of(note));
        when(reminderRepository.cancelActiveByNoteAndUser(
                eq(12L),
                eq(8L),
                anyList(),
                any(),
                any(LocalDateTime.class)
        )).thenReturn(1);

        assertFalse(service.claimReminder(21L).isPresent());

        verify(reminderRepository, never()).claimDueReminder(
                anyLong(),
                any(LocalDateTime.class),
                any(LocalDateTime.class),
                anyInt(),
                any(),
                any(),
                anyString()
        );
    }

    // Tests that a missing reminder yields no claim.
    @Test
    void returnsEmptyWhenReminderDoesNotExist() {

        when(reminderRepository.findById(99L)).thenReturn(Optional.empty());

        assertFalse(service.claimReminder(99L).isPresent());

        verifyNoInteractions(noteRepository);
        verify(reminderRepository, never()).claimDueReminder(
                anyLong(), any(), any(), anyInt(), any(), any(), anyString());
    }

    // Tests that a deleted note prevents the claim.
    @Test
    void returnsEmptyWhenNoteNoLongerExists() {

        when(reminderRepository.findById(21L)).thenReturn(Optional.of(reminder));
        when(noteRepository.findByIdAndUser_IdForUpdate(12L, 8L))
                .thenReturn(Optional.empty());

        assertFalse(service.claimReminder(21L).isPresent());

        verify(reminderRepository, never()).claimDueReminder(
                anyLong(), any(), any(), anyInt(), any(), any(), anyString());
    }

    // Tests that a lost race for the reminder yields no claim.
    @Test
    void returnsEmptyWhenAnotherWorkerWonTheClaim() {

        when(reminderRepository.findById(21L)).thenReturn(Optional.of(reminder));
        when(noteRepository.findByIdAndUser_IdForUpdate(12L, 8L))
                .thenReturn(Optional.of(note));
        when(reminderRepository.claimDueReminder(
                eq(21L),
                any(LocalDateTime.class),
                any(LocalDateTime.class),
                eq(ReminderClaimService.MAX_ATTEMPTS),
                any(),
                any(),
                anyString()
        )).thenReturn(0);

        assertFalse(service.claimReminder(21L).isPresent());
    }

    // Tests that exhausted retries are failed in bulk.
    @Test
    void failsExhaustedRemindersInBulk() {

        when(reminderRepository.failExhaustedReminders(
                any(LocalDateTime.class),
                any(LocalDateTime.class),
                eq(ReminderClaimService.MAX_ATTEMPTS),
                any(),
                any(),
                any(),
                eq("RETRIES_EXHAUSTED")
        )).thenReturn(2);

        service.failExhaustedReminders();

        verify(reminderRepository).failExhaustedReminders(
                any(LocalDateTime.class),
                any(LocalDateTime.class),
                eq(ReminderClaimService.MAX_ATTEMPTS),
                any(),
                any(),
                any(),
                eq("RETRIES_EXHAUSTED"));
    }
}
