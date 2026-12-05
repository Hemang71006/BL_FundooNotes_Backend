package com.fundoonotes.service.impl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.mockito.Mockito.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Reminder Integration - Reminder Processor Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the reminder processor that coordinates claiming and delivery.
 * Verifies that delivery only happens for a successful claim and that the
 * claim token is passed to the delivery service unchanged.
 */

@ExtendWith(MockitoExtension.class)
class ReminderProcessorTest {

    // Mock claim service.
    @Mock
    private ReminderClaimService reminderClaimService;

    // Mock delivery service.
    @Mock
    private ReminderDeliveryService reminderDeliveryService;

    // Processor under test.
    @InjectMocks
    private ReminderProcessor reminderProcessor;

    // Tests that a successful claim triggers delivery.
    @Test
    void processReminderDeliversAfterSuccessfulClaim() {

        when(reminderClaimService.claimReminder(25L))
                .thenReturn(Optional.of("claim-token"));

        reminderProcessor.processReminder(25L);

        verify(reminderDeliveryService)
                .deliverClaimedReminder(25L, "claim-token");
    }

    // Tests that a failed claim does not trigger delivery.
    @Test
    void processReminderSkipsDeliveryWithoutClaim() {

        when(reminderClaimService.claimReminder(25L))
                .thenReturn(Optional.empty());

        reminderProcessor.processReminder(25L);

        verifyNoInteractions(reminderDeliveryService);
    }

    // Tests that the reminder id is forwarded to the claim service.
    @Test
    void processReminderClaimsRequestedReminder() {

        when(reminderClaimService.claimReminder(31L))
                .thenReturn(Optional.empty());

        reminderProcessor.processReminder(31L);

        verify(reminderClaimService).claimReminder(31L);
    }

    // Tests that each call delivers with its own claim token.
    @Test
    void processReminderUsesTheReturnedToken() {

        when(reminderClaimService.claimReminder(41L))
                .thenReturn(Optional.of("token-41"));

        reminderProcessor.processReminder(41L);

        verify(reminderDeliveryService)
                .deliverClaimedReminder(41L, "token-41");
        verify(reminderDeliveryService, never())
                .deliverClaimedReminder(41L, "other-token");
    }

    // Tests that claim failures are propagated to the caller.
    @Test
    void processReminderPropagatesClaimFailure() {

        when(reminderClaimService.claimReminder(51L))
                .thenThrow(new IllegalStateException("claim failure"));

        org.junit.jupiter.api.Assertions.assertThrows(
                IllegalStateException.class,
                () -> reminderProcessor.processReminder(51L)
        );

        verifyNoInteractions(reminderDeliveryService);
    }
}
