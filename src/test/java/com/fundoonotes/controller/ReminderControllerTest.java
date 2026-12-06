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

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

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
 * Tests the reminder request endpoint with a standalone MockMvc.
 * Verifies accepted responses, note and user propagation, validation, and
 * rejection of invalid reminder times.
 */

@ExtendWith(MockitoExtension.class)
class ReminderControllerTest {

    // Mock reminder service so no broker or database is used.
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

    // Tests that a valid reminder request returns HTTP 202.
    @Test
    void requestReminderReturnsAccepted() throws Exception {

        mockMvc.perform(post("/api/notes/15/reminders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(futureBody()))
                .andExpect(status().isAccepted())
                .andExpect(content().string("Reminder request accepted for processing"));
    }

    // Tests that the path note id is forwarded to the service.
    @Test
    void requestReminderForwardsNoteId() throws Exception {

        mockMvc.perform(post("/api/notes/27/reminders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(futureBody()))
                .andExpect(status().isAccepted());

        verify(reminderService).requestReminder(
                eq(27L), any(ReminderRequest.class), eq("hemang@example.com"));
    }

    // Tests that the authenticated email is forwarded to the service.
    @Test
    void requestReminderForwardsAuthenticatedEmail() throws Exception {

        mockMvc.perform(post("/api/notes/15/reminders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(futureBody()))
                .andExpect(status().isAccepted());

        verify(reminderService).requestReminder(
                eq(15L), any(ReminderRequest.class), eq("hemang@example.com"));
    }

    // Tests that a past reminder time is rejected with HTTP 400.
    @Test
    void requestReminderWithPastTimeReturnsBadRequest() throws Exception {

        String body = "{\"reminderAt\":\"" + LocalDateTime.now().minusDays(1) + "\"}";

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

    // Returns a valid future reminder body.
    private String futureBody() {

        return "{\"reminderAt\":\"" + LocalDateTime.now().plusDays(1) + "\"}";
    }
}
