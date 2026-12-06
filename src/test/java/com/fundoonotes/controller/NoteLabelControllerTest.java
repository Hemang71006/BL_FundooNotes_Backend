package com.fundoonotes.controller;

import com.fundoonotes.dto.response.LabelResponse;
import com.fundoonotes.service.LabelService;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Note Label Management - Controller Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the NoteLabelController endpoints for linking and unlinking labels.
 * Verifies responses and confirms that the authenticated email is forwarded
 * to the label service for ownership checks.
 */

@ExtendWith(MockitoExtension.class)
class NoteLabelControllerTest {

    // Mocks the label service used by the note-label endpoints.
    @Mock
    private LabelService labelService;

    private MockMvc mockMvc;

    // Builds the controller and registers an authenticated principal.
    @BeforeEach
    void setUp() {

        NoteLabelController controller = new NoteLabelController(labelService);

        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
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

    // Tests that adding a label to a note returns HTTP 200 and the label.
    @Test
    void addLabelToNoteReturnsOk() throws Exception {

        when(labelService.addLabelToNote(10L, 5L, "hemang@example.com"))
                .thenReturn(new LabelResponse(5L, "Work", "#00ff00"));

        mockMvc.perform(post("/api/notes/10/labels/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.name").value("Work"));
    }

    // Tests that the add endpoint forwards both ids to the service.
    @Test
    void addLabelToNoteForwardsIdsToService() throws Exception {

        when(labelService.addLabelToNote(7L, 3L, "hemang@example.com"))
                .thenReturn(new LabelResponse(3L, "Personal", null));

        mockMvc.perform(post("/api/notes/7/labels/3"))
                .andExpect(status().isOk());

        verify(labelService).addLabelToNote(7L, 3L, "hemang@example.com");
    }

    // Tests that removing a label from a note returns HTTP 204.
    @Test
    void removeLabelFromNoteReturnsNoContent() throws Exception {

        mockMvc.perform(delete("/api/notes/10/labels/5"))
                .andExpect(status().isNoContent());

        verify(labelService).removeLabelFromNote(10L, 5L, "hemang@example.com");
    }

    // Tests that the remove endpoint supports different note and label ids.
    @Test
    void removeLabelFromNoteForwardsDifferentIds() throws Exception {

        mockMvc.perform(delete("/api/notes/22/labels/9"))
                .andExpect(status().isNoContent());

        verify(labelService).removeLabelFromNote(22L, 9L, "hemang@example.com");
    }

    // Tests that adding the same label twice is still handled by the service.
    @Test
    void addLabelToNoteCanBeCalledRepeatedly() throws Exception {

        when(labelService.addLabelToNote(1L, 1L, "hemang@example.com"))
                .thenReturn(new LabelResponse(1L, "Duplicate", null));

        mockMvc.perform(post("/api/notes/1/labels/1"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/notes/1/labels/1"))
                .andExpect(status().isOk());

        verify(labelService, org.mockito.Mockito.times(2))
                .addLabelToNote(1L, 1L, "hemang@example.com");
    }
}
