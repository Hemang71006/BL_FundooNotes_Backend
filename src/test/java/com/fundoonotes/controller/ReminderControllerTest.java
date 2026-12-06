package com.fundoonotes.controller;

import com.fundoonotes.dto.request.ReminderRequest;
import com.fundoonotes.dto.response.ReminderResponse;
import com.fundoonotes.entity.ReminderStatus;
import com.fundoonotes.service.ReminderService;
import com.fundoonotes.util.ReminderTime;

import jakarta.validation.Validation;
import jakarta.validation.Validator;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.SpringValidatorAdapter;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Reminder Integration - Reminder Controller Tests
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests every reminder REST endpoint with a standalone MockMvc.
 * Verifies owner propagation, request validation, response mapping, and
 * lifecycle actions without touching the broker or database.
 */

@ExtendWith(MockitoExtension.class)
class ReminderControllerTest {

    // Mock reminder service so no broker or database is used.
    @Mock
    private ReminderService reminderService;

    // MockMvc instance used to call the controller.
    private MockMvc mockMvc;

    // Provides the Jakarta Validator used for @Valid request validation.
    private final Validator validator =
            Validation.buildDefaultValidatorFactory().getValidator();

    // Builds the controller and installs an authenticated principal.
    @BeforeEach
    void setUp() {

        ReminderController controller = new ReminderController(reminderService);

        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setCustomArgumentResolvers(
                        new AuthenticationPrincipalArgumentResolver())
                .setValidator(new SpringValidatorAdapter(validator))
                .build();

        UserDetails userDetails = User
                .withUsername("hemang@example.com")
                .password("password")
                .authorities(List.of())
                .build();

        Authentication authentication = new UsernamePasswordAuthenticationToken(
                userDetails, null, userDetails.getAuthorities());

        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    // Clears the security context after every test.
    @AfterEach
    void tearDown() {

        SecurityContextHolder.clearContext();
    }

    // Builds a reminder response for the supplied identifier.
    private ReminderResponse response(Long id) {

        return new ReminderResponse(
                id,
                10L,
                "Study Java",
                ReminderTime.now().plusHours(1),
                ReminderStatus.PENDING,
                ReminderTime.now(),
                ReminderTime.now(),
                null,
                0
        );
    }

    // Returns a valid future reminder body.
    private String futureBody() {

        return "{\"reminderAt\":\"" + ReminderTime.now().plusDays(1) + "\"}";
    }

    // Tests that a valid reminder request returns HTTP 202.
    @Test
    void requestReminderReturnsAccepted() throws Exception {

        mockMvc.perform(post("/api/notes/15/reminders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(futureBody()))
                .andExpect(status().isAccepted())
                .andExpect(content().string(
                        "Reminder request accepted for processing"));
    }

    // Tests that the path note id and principal are forwarded to the service.
    @Test
    void requestReminderForwardsNoteIdAndEmail() throws Exception {

        mockMvc.perform(post("/api/notes/27/reminders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(futureBody()))
                .andExpect(status().isAccepted());

        verify(reminderService).createReminder(
                eq(27L), any(ReminderRequest.class), eq("hemang@example.com"));
    }

    // Tests that a past reminder time is rejected with HTTP 400.
    @Test
    void requestReminderWithPastTimeReturnsBadRequest() throws Exception {

        String body = "{\"reminderAt\":\""
                + ReminderTime.now().minusDays(1) + "\"}";

        mockMvc.perform(post("/api/notes/15/reminders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(reminderService);
    }

    // Tests that a missing reminder time is rejected with HTTP 400.
    @Test
    void requestReminderWithMissingTimeReturnsBadRequest() throws Exception {

        mockMvc.perform(post("/api/notes/15/reminders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(reminderService);
    }

    // Tests that all reminders are returned for the owner.
    @Test
    void listsAllReminders() throws Exception {

        when(reminderService.getReminders("hemang@example.com"))
                .thenReturn(List.of(response(21L)));

        mockMvc.perform(get("/api/notes/reminders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(21))
                .andExpect(jsonPath("$[0].noteTitle").value("Study Java"));
    }

    // Tests that upcoming reminders are returned for the owner.
    @Test
    void listsUpcomingReminders() throws Exception {

        when(reminderService.getUpcomingReminders("hemang@example.com"))
                .thenReturn(List.of(response(21L)));

        mockMvc.perform(get("/api/notes/reminders/upcoming"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("PENDING"));
    }

    // Tests that reminders for a single note are returned.
    @Test
    void listsRemindersForNote() throws Exception {

        when(reminderService.getNoteReminders(10L, "hemang@example.com"))
                .thenReturn(List.of(response(21L)));

        mockMvc.perform(get("/api/notes/10/reminders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].noteId").value(10));

        verify(reminderService).getNoteReminders(10L, "hemang@example.com");
    }

    // Tests that an owned reminder can be rescheduled.
    @Test
    void updatesReminder() throws Exception {

        when(reminderService.updateReminder(
                eq(21L), any(ReminderRequest.class), eq("hemang@example.com")))
                .thenReturn(response(21L));

        mockMvc.perform(put("/api/notes/reminders/21")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(futureBody()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(21));
    }

    // Tests that an update with a past time is rejected.
    @Test
    void updateReminderWithPastTimeReturnsBadRequest() throws Exception {

        String body = "{\"reminderAt\":\""
                + ReminderTime.now().minusDays(1) + "\"}";

        mockMvc.perform(put("/api/notes/reminders/21")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(reminderService);
    }

    // Tests that a reminder can be cancelled.
    @Test
    void cancelsReminder() throws Exception {

        ReminderResponse cancelled = new ReminderResponse(
                21L, 10L, "Study Java", ReminderTime.now().plusHours(1),
                ReminderStatus.CANCELLED, ReminderTime.now(),
                ReminderTime.now(), null, 0);

        when(reminderService.cancelReminder(21L, "hemang@example.com"))
                .thenReturn(cancelled);

        mockMvc.perform(patch("/api/notes/reminders/21/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    // Tests that a reminder can be marked complete.
    @Test
    void completesReminder() throws Exception {

        ReminderResponse completed = new ReminderResponse(
                21L, 10L, "Study Java", ReminderTime.now().plusHours(1),
                ReminderStatus.COMPLETED, ReminderTime.now(),
                ReminderTime.now(), null, 0);

        when(reminderService.completeReminder(21L, "hemang@example.com"))
                .thenReturn(completed);

        mockMvc.perform(patch("/api/notes/reminders/21/complete"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    // Tests that a reminder can be deleted with HTTP 204.
    @Test
    void deletesReminder() throws Exception {

        mockMvc.perform(delete("/api/notes/reminders/21"))
                .andExpect(status().isNoContent());

        verify(reminderService).deleteReminder(21L, "hemang@example.com");
    }
}
