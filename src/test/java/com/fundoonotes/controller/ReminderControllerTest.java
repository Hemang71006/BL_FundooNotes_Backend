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

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Reminder Integration - Controller Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the reminder REST endpoints using a standalone MockMvc setup.
 * Verifies creation, listing, updates, cancellation, completion, deletion,
 * validation, and authenticated user propagation.
 */

@ExtendWith(MockitoExtension.class)
class ReminderControllerTest {

    // Mock reminder service so no database or brokers are used.
    @Mock
    private ReminderService reminderService;

    // MockMvc instance used to call the controller.
    private MockMvc mockMvc;

    // Provides the Jakarta Validator used for @Valid request validation.
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    // Builds the controller and installs an authenticated principal.
    @BeforeEach
    void setUp() {

        ReminderController controller = new ReminderController(reminderService);

        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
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

    // Builds a sample reminder response.
    private ReminderResponse response(Long id) {

        LocalDateTime now = ReminderTime.now();

        return new ReminderResponse(
                id, 15L, "Test Note", now.plusDays(1),
                ReminderStatus.PENDING, now, now, null, 0
        );
    }

    // Returns a valid future reminder body.
    private String futureBody() {

        return "{\"reminderAt\":\"" + ReminderTime.now().plusDays(1) + "\"}";
    }

    // Tests that creating a reminder returns HTTP 202.
    @Test
    void createReminderReturnsAccepted() throws Exception {

        when(reminderService.createReminder(eq(15L), any(ReminderRequest.class),
                eq("hemang@example.com"))).thenReturn(response(1L));

        mockMvc.perform(post("/api/notes/15/reminders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(futureBody()))
                .andExpect(status().isAccepted());
    }

    // Tests that all reminders for the authenticated user are returned.
    @Test
    void getRemindersReturnsList() throws Exception {

        when(reminderService.getReminders("hemang@example.com"))
                .thenReturn(List.of(response(1L)));

        mockMvc.perform(get("/api/notes/reminders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1));
    }

    // Tests that upcoming reminders are returned.
    @Test
    void getUpcomingRemindersReturnsList() throws Exception {

        when(reminderService.getUpcomingReminders("hemang@example.com"))
                .thenReturn(List.of(response(2L)));

        mockMvc.perform(get("/api/notes/reminders/upcoming"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(2));
    }

    // Tests that reminders for a specific note are returned.
    @Test
    void getNoteRemindersReturnsList() throws Exception {

        when(reminderService.getNoteReminders(15L, "hemang@example.com"))
                .thenReturn(List.of(response(3L)));

        mockMvc.perform(get("/api/notes/15/reminders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(3));
    }

    // Tests that updating a reminder returns the updated resource.
    @Test
    void updateReminderReturnsUpdatedResource() throws Exception {

        when(reminderService.updateReminder(eq(4L), any(ReminderRequest.class),
                eq("hemang@example.com"))).thenReturn(response(4L));

        mockMvc.perform(put("/api/notes/reminders/4")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(futureBody()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(4));
    }

    // Tests that cancelling a reminder returns the cancelled resource.
    @Test
    void cancelReminderReturnsResource() throws Exception {

        when(reminderService.cancelReminder(5L, "hemang@example.com"))
                .thenReturn(response(5L));

        mockMvc.perform(patch("/api/notes/reminders/5/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5));
    }

    // Tests that completing a reminder returns the completed resource.
    @Test
    void completeReminderReturnsResource() throws Exception {

        when(reminderService.completeReminder(6L, "hemang@example.com"))
                .thenReturn(response(6L));

        mockMvc.perform(patch("/api/notes/reminders/6/complete"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(6));
    }

    // Tests that deleting a reminder returns HTTP 204.
    @Test
    void deleteReminderReturnsNoContent() throws Exception {

        mockMvc.perform(delete("/api/notes/reminders/7"))
                .andExpect(status().isNoContent());

        verify(reminderService).deleteReminder(7L, "hemang@example.com");
    }

    // Tests that a past reminder time is rejected with HTTP 400.
    @Test
    void createReminderWithPastTimeReturnsBadRequest() throws Exception {

        String body = "{\"reminderAt\":\"" + ReminderTime.now().minusDays(1) + "\"}";

        mockMvc.perform(post("/api/notes/15/reminders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }
}
