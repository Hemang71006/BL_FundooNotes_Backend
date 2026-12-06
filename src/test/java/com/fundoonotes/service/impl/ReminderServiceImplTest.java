package com.fundoonotes.service.impl;

import com.fundoonotes.dto.request.ReminderRequest;
import com.fundoonotes.dto.response.ReminderResponse;
import com.fundoonotes.entity.Note;
import com.fundoonotes.entity.Reminder;
import com.fundoonotes.entity.ReminderStatus;
import com.fundoonotes.entity.User;
import com.fundoonotes.event.ReminderEvent;
import com.fundoonotes.repository.NoteRepository;
import com.fundoonotes.repository.ReminderRepository;
import com.fundoonotes.repository.UserRepository;
import com.fundoonotes.util.ReminderTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Reminder Integration - Reminder Service Tests
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests durable reminder creation and lifecycle management.
 * Verifies ownership, scheduling validation, event publication, and the
 * note-driven cancellation and deletion hooks.
 */

@ExtendWith(MockitoExtension.class)
class ReminderServiceImplTest {

    // Mock note repository used for ownership checks.
    @Mock
    private NoteRepository noteRepository;

    // Mock user repository used to resolve the authenticated principal.
    @Mock
    private UserRepository userRepository;

    // Mock reminder repository used for persistence.
    @Mock
    private ReminderRepository reminderRepository;

    // Mock publisher that receives reminder wake-up events.
    @Mock
    private ApplicationEventPublisher eventPublisher;

    // Service under test.
    private ReminderServiceImpl reminderService;

    // Authenticated owner used by every test.
    private User user;

    // Owned note used by every test.
    private Note note;

    // Fixed authenticated email.
    private static final String EMAIL = "hemang@example.com";

    // Builds the service and its shared fixtures.
    @BeforeEach
    void setUp() {

        reminderService = new ReminderServiceImpl(
                noteRepository, userRepository, reminderRepository, eventPublisher);

        user = new User();
        user.setId(1L);
        user.setEmail(EMAIL);

        note = new Note();
        note.setId(10L);
        note.setTitle("Study Java");
        note.setUser(user);
    }

    // Builds a request with a future reminder time.
    private ReminderRequest futureRequest() {

        ReminderRequest request = new ReminderRequest();
        request.setReminderAt(ReminderTime.now().plusHours(2));
        return request;
    }

    // Builds a persisted reminder with the supplied status.
    private Reminder reminder(ReminderStatus status) {

        Reminder reminder = new Reminder();
        reminder.setId(21L);
        reminder.setNote(note);
        reminder.setUser(user);
        reminder.setReminderAt(ReminderTime.now().plusHours(1));
        reminder.setStatus(status);
        reminder.setRetryCount(2);
        reminder.setCreatedAt(ReminderTime.now());
        reminder.setUpdatedAt(ReminderTime.now());
        return reminder;
    }

    // Stubs the authenticated user lookup.
    private void stubUser() {

        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(user));
    }

    // Tests that a reminder is persisted for an owned active note.
    @Test
    void createsReminderForOwnedNote() {

        stubUser();
        when(noteRepository.findByIdAndUser_IdForUpdate(10L, 1L))
                .thenReturn(Optional.of(note));
        when(reminderRepository.saveAndFlush(any(Reminder.class)))
                .thenAnswer(invocation -> {
                    Reminder saved = invocation.getArgument(0);
                    saved.setId(21L);
                    saved.setCreatedAt(ReminderTime.now());
                    saved.setUpdatedAt(ReminderTime.now());
                    return saved;
                });

        ReminderResponse response =
                reminderService.createReminder(10L, futureRequest(), EMAIL);

        assertEquals(21L, response.getId());
        assertEquals(10L, response.getNoteId());
        assertEquals("Study Java", response.getNoteTitle());
        assertEquals(ReminderStatus.PENDING, response.getStatus());
        verify(reminderRepository).saveAndFlush(any(Reminder.class));
    }

    // Tests that creating a reminder publishes the persisted identifier.
    @Test
    void createReminderPublishesPersistedEvent() {

        stubUser();
        when(noteRepository.findByIdAndUser_IdForUpdate(10L, 1L))
                .thenReturn(Optional.of(note));
        when(reminderRepository.saveAndFlush(any(Reminder.class)))
                .thenAnswer(invocation -> {
                    Reminder saved = invocation.getArgument(0);
                    saved.setId(21L);
                    return saved;
                });

        reminderService.createReminder(10L, futureRequest(), EMAIL);

        ArgumentCaptor<ReminderEvent> captor =
                ArgumentCaptor.forClass(ReminderEvent.class);
        verify(eventPublisher).publishEvent(captor.capture());
        assertEquals(21L, captor.getValue().reminderId());
    }

    // Tests that a note owned by somebody else is hidden.
    @Test
    void createReminderRejectsUnknownOwnedNote() {

        stubUser();
        when(noteRepository.findByIdAndUser_IdForUpdate(99L, 1L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> reminderService.createReminder(99L, futureRequest(), EMAIL));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verifyNoInteractions(eventPublisher);
    }

    // Tests that a reminder cannot be scheduled for a trashed note.
    @Test
    void createReminderRejectsTrashedNote() {

        note.setTrashed(true);
        stubUser();
        when(noteRepository.findByIdAndUser_IdForUpdate(10L, 1L))
                .thenReturn(Optional.of(note));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> reminderService.createReminder(10L, futureRequest(), EMAIL));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(reminderRepository, never()).saveAndFlush(any(Reminder.class));
    }

    // Tests that a past reminder time is rejected before persistence.
    @Test
    void createReminderRejectsPastTime() {

        stubUser();
        when(noteRepository.findByIdAndUser_IdForUpdate(10L, 1L))
                .thenReturn(Optional.of(note));

        ReminderRequest request = new ReminderRequest();
        request.setReminderAt(ReminderTime.now().minusMinutes(1));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> reminderService.createReminder(10L, request, EMAIL));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verifyNoInteractions(eventPublisher);
    }

    // Tests that the authenticated user must exist.
    @Test
    void rejectsUnknownAuthenticatedUser() {

        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> reminderService.getReminders(EMAIL));

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
    }

    // Tests that all reminders are mapped for the owner.
    @Test
    void returnsAllRemindersForOwner() {

        stubUser();
        when(reminderRepository
                .findByUser_IdOrderByReminderAtAscCreatedAtAsc(1L))
                .thenReturn(List.of(reminder(ReminderStatus.PENDING)));

        List<ReminderResponse> responses = reminderService.getReminders(EMAIL);

        assertEquals(1, responses.size());
        assertEquals(21L, responses.get(0).getId());
    }

    // Tests that upcoming reminders query pending reminders only.
    @Test
    void returnsUpcomingPendingReminders() {

        stubUser();
        when(reminderRepository
                .findByUser_IdAndStatusAndReminderAtGreaterThanEqualOrderByReminderAtAsc(
                        eq(1L), eq(ReminderStatus.PENDING), any(LocalDateTime.class)))
                .thenReturn(List.of(reminder(ReminderStatus.PENDING)));

        List<ReminderResponse> responses =
                reminderService.getUpcomingReminders(EMAIL);

        assertEquals(1, responses.size());
        assertEquals(ReminderStatus.PENDING, responses.get(0).getStatus());
    }

    // Tests that note reminders require ownership of the note.
    @Test
    void getNoteRemindersRejectsForeignNote() {

        stubUser();
        when(noteRepository.findByIdAndUser_Id(99L, 1L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> reminderService.getNoteReminders(99L, EMAIL));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verifyNoInteractions(reminderRepository);
    }

    // Tests that updating a pending reminder resets retry state.
    @Test
    void updateReminderResetsDeliveryState() {

        Reminder reminder = reminder(ReminderStatus.PENDING);
        reminder.setClaimToken("old-token");
        reminder.setRetryCount(3);
        reminder.setNextAttemptAt(ReminderTime.now());
        reminder.setProcessingStartedAt(ReminderTime.now());
        reminder.setLastFailure("OLD_FAILURE");

        stubUser();
        when(reminderRepository.lockByIdAndUser_Id(21L, 1L))
                .thenReturn(Optional.of(reminder));
        when(reminderRepository.save(reminder)).thenReturn(reminder);

        ReminderResponse response =
                reminderService.updateReminder(21L, futureRequest(), EMAIL);

        assertEquals(ReminderStatus.PENDING, response.getStatus());
        assertEquals(0, reminder.getRetryCount());
        assertNull(reminder.getClaimToken());
        assertNull(reminder.getNextAttemptAt());
        assertNull(reminder.getProcessingStartedAt());
        assertNull(reminder.getLastFailure());
        assertNull(reminder.getDeliveredAt());
        verify(eventPublisher).publishEvent(any(ReminderEvent.class));
    }

    // Tests that only pending or failed reminders can be edited.
    @Test
    void updateReminderRejectsCompletedReminder() {

        stubUser();
        when(reminderRepository.lockByIdAndUser_Id(21L, 1L))
                .thenReturn(Optional.of(reminder(ReminderStatus.COMPLETED)));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> reminderService.updateReminder(21L, futureRequest(), EMAIL));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
    }

    // Tests that a trashed note blocks reminder updates.
    @Test
    void updateReminderRejectsTrashedNote() {

        note.setTrashed(true);
        stubUser();
        when(reminderRepository.lockByIdAndUser_Id(21L, 1L))
                .thenReturn(Optional.of(reminder(ReminderStatus.FAILED)));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> reminderService.updateReminder(21L, futureRequest(), EMAIL));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    // Tests that cancelling moves a pending reminder to cancelled.
    @Test
    void cancelReminderMarksItCancelled() {

        Reminder reminder = reminder(ReminderStatus.PENDING);
        stubUser();
        when(reminderRepository.lockByIdAndUser_Id(21L, 1L))
                .thenReturn(Optional.of(reminder));
        when(reminderRepository.save(reminder)).thenReturn(reminder);

        ReminderResponse response = reminderService.cancelReminder(21L, EMAIL);

        assertEquals(ReminderStatus.CANCELLED, response.getStatus());
        assertNull(reminder.getClaimToken());
    }

    // Tests that completing moves a failed reminder to completed.
    @Test
    void completeReminderMarksItCompleted() {

        Reminder reminder = reminder(ReminderStatus.FAILED);
        stubUser();
        when(reminderRepository.lockByIdAndUser_Id(21L, 1L))
                .thenReturn(Optional.of(reminder));
        when(reminderRepository.save(reminder)).thenReturn(reminder);

        ReminderResponse response = reminderService.completeReminder(21L, EMAIL);

        assertEquals(ReminderStatus.COMPLETED, response.getStatus());
    }

    // Tests that deleting an owned reminder removes it.
    @Test
    void deleteReminderRemovesOwnedEntity() {

        Reminder reminder = reminder(ReminderStatus.SENT);
        stubUser();
        when(reminderRepository.lockByIdAndUser_Id(21L, 1L))
                .thenReturn(Optional.of(reminder));

        reminderService.deleteReminder(21L, EMAIL);

        verify(reminderRepository).delete(reminder);
    }

    // Tests that deleting an unknown reminder returns not found.
    @Test
    void deleteReminderRejectsUnknownReminder() {

        stubUser();
        when(reminderRepository.lockByIdAndUser_Id(99L, 1L))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> reminderService.deleteReminder(99L, EMAIL));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    // Tests that trashing a note cancels active reminders in bulk.
    @Test
    void cancelActiveForNoteDelegatesToRepository() {

        reminderService.cancelActiveForNote(10L, 1L);

        verify(reminderRepository).cancelActiveByNoteAndUser(
                eq(10L),
                eq(1L),
                eq(List.of(
                        ReminderStatus.PENDING,
                        ReminderStatus.PROCESSING,
                        ReminderStatus.FAILED)),
                eq(ReminderStatus.CANCELLED),
                any(LocalDateTime.class));
    }

    // Tests that permanently deleting a note removes its reminders.
    @Test
    void deleteForNoteDelegatesToRepository() {

        reminderService.deleteForNote(10L, 1L);

        verify(reminderRepository).deleteByNote_IdAndUser_Id(10L, 1L);
    }
}
