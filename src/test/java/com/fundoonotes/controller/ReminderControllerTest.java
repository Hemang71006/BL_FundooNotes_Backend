package com.fundoonotes.controller;

import com.fundoonotes.dto.request.ReminderRequest;
import com.fundoonotes.service.ReminderService;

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
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : RabbitMQ Messaging - Reminder Controller Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the reminder REST endpoint using a standalone MockMvc setup.
 * Verifies accepted responses, request validation, authenticated user
 * propagation, and service failure handling.
 */

@ExtendWith(MockitoExtension.class)
class ReminderControllerTest {

    // Mocks the reminder service so no RabbitMQ broker is required.
    @Mock
    private ReminderService reminderService;

    // MockMvc instance used to call the controller.
    private MockMvc mockMvc;

    // Provides the Jakarta Validator used for @Valid request validation.
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    // Builds the controller and installs an authenticated principal.
    @BeforeEach
    void setUp() {

        ReminderController reminderController = new ReminderController(reminderService);

        mockMvc = MockMvcBuilders.standaloneSetup(reminderController)
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .setValidator(new SpringValidatorAdapter(validator))
                .build();

        UserDetails userDetails = User
                .withUsername("hemang@example.com")
                .password("password")
                .authorities(List.of())
                .build();

        Authentication authentication = new UsernamePasswordAuthenticationToken(
                userDetails,
                null,
                userDetails.getAuthorities()
        );

        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    // Clears the security context after every test.
    @AfterEach
    void tearDown() {

        SecurityContextHolder.clearContext();
    }

    // Returns a future reminder time as an ISO string.
    private String futureReminderJson() {

        return "{\"reminderAt\":\"" + LocalDateTime.now().plusDays(1) + "\"}";
    }

    // Tests that a valid reminder request returns HTTP 202 with a message.
    @Test
    void requestReminderReturnsAccepted() throws Exception {

        doNothing().when(reminderService)
                .requestReminder(eq(15L), any(ReminderRequest.class), eq("hemang@example.com"));

        mockMvc.perform(post("/api/notes/15/reminders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(futureReminderJson()))
                .andExpect(status().isAccepted())
                .andExpect(content().string("Reminder request accepted for processing"));
    }

    // Tests that the service receives the note id and authenticated email.
    @Test
    void requestReminderDelegatesToService() throws Exception {

        mockMvc.perform(post("/api/notes/21/reminders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(futureReminderJson()))
                .andExpect(status().isAccepted());

        verify(reminderService)
                .requestReminder(eq(21L), any(ReminderRequest.class), eq("hemang@example.com"));
    }

    // Tests that a missing reminder time is rejected with HTTP 400.
    @Test
    void requestReminderWithoutTimeReturnsBadRequest() throws Exception {

        mockMvc.perform(post("/api/notes/15/reminders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    // Tests that a past reminder time is rejected with HTTP 400.
    @Test
    void requestReminderWithPastTimeReturnsBadRequest() throws Exception {

        String body = "{\"reminderAt\":\"" + LocalDateTime.now().minusDays(1) + "\"}";

        mockMvc.perform(post("/api/notes/15/reminders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    // Tests that a service not-found failure is surfaced as HTTP 404.
    @Test
    void requestReminderForMissingNoteReturnsNotFound() throws Exception {

        doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Note not found"))
                .when(reminderService)
                .requestReminder(eq(99L), any(ReminderRequest.class), eq("hemang@example.com"));

        mockMvc.perform(post("/api/notes/99/reminders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(futureReminderJson()))
                .andExpect(status().isNotFound());
    }

    // Tests that a non-numeric note id is rejected with HTTP 400.
    @Test
    void requestReminderWithInvalidNoteIdReturnsBadRequest() throws Exception {

        mockMvc.perform(post("/api/notes/not-a-number/reminders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(futureReminderJson()))
                .andExpect(status().isBadRequest());
    }
}
