package com.fundoonotes.service.impl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Reminder Integration - Reminder Processor Tests
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the claim-then-deliver orchestration boundary.
 * Verifies that delivery only runs with a valid claim token and that
 * failures from either collaborator are not silently swallowed.
 */

@ExtendWith(MockitoExtension.class)
class ReminderProcessorTest {

    // Mock claim service that decides whether work may start.
    @Mock
    private ReminderClaimService reminderClaimService;

    // Mock delivery service that sends the reminder email.
    @Mock
    private ReminderDeliveryService reminderDeliveryService;

    // Processor under test.
    private ReminderProcessor processor;

    // Builds the processor with the mocked collaborators.
    @BeforeEach
    void setUp() {

        processor = new ReminderProcessor(
                reminderClaimService, reminderDeliveryService);
    }

    // Tests that a successful claim triggers delivery with the same token.
    @Test
    void deliversWithClaimToken() {

        when(reminderClaimService.claimReminder(21L))
                .thenReturn(Optional.of("claim-token"));

        processor.processReminder(21L);

        verify(reminderDeliveryService)
                .deliverClaimedReminder(21L, "claim-token");
    }

    // Tests that an unsuccessful claim skips delivery entirely.
    @Test
    void skipsDeliveryWithoutClaim() {

        when(reminderClaimService.claimReminder(21L))
                .thenReturn(Optional.empty());

        processor.processReminder(21L);

        verifyNoInteractions(reminderDeliveryService);
    }

    // Tests that the reminder identifier is passed to the claim service.
    @Test
    void passesReminderIdToClaimService() {

        when(reminderClaimService.claimReminder(42L))
                .thenReturn(Optional.of("token-42"));

        processor.processReminder(42L);

        verify(reminderClaimService).claimReminder(42L);
        verify(reminderDeliveryService)
                .deliverClaimedReminder(42L, "token-42");
    }

    // Tests that independent reminders are orchestrated independently.
    @Test
    void processesEachReminderIndependently() {

        when(reminderClaimService.claimReminder(21L))
                .thenReturn(Optional.of("token-21"));
        when(reminderClaimService.claimReminder(22L))
                .thenReturn(Optional.empty());

        processor.processReminder(21L);
        processor.processReminder(22L);

        verify(reminderDeliveryService)
                .deliverClaimedReminder(21L, "token-21");
        verify(reminderDeliveryService, never())
                .deliverClaimedReminder(eq(22L), anyString());
    }

    // Tests that claim failures propagate to the scheduler.
    @Test
    void propagatesClaimFailure() {

        when(reminderClaimService.claimReminder(21L))
                .thenThrow(new IllegalStateException("claim failed"));

        assertThrows(IllegalStateException.class,
                () -> processor.processReminder(21L));

        verifyNoInteractions(reminderDeliveryService);
    }

    // Tests that delivery failures propagate after a successful claim.
    @Test
    void propagatesDeliveryFailure() {

        when(reminderClaimService.claimReminder(21L))
                .thenReturn(Optional.of("claim-token"));
        doThrow(new IllegalStateException("delivery failed"))
                .when(reminderDeliveryService)
                .deliverClaimedReminder(21L, "claim-token");

        assertThrows(IllegalStateException.class,
                () -> processor.processReminder(21L));
    }
}
