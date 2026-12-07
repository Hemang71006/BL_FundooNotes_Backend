package com.fundoonotes.controller;

import com.fundoonotes.dto.request.NoteRequest;
import com.fundoonotes.dto.response.NoteResponse;
import com.fundoonotes.service.NoteService;

import com.fasterxml.jackson.databind.ObjectMapper;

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
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Notes Management - Controller Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the NoteController REST endpoints using a standalone MockMvc setup.
 * Verifies note creation, retrieval, update, deletion, and status changes
 * with a mocked NoteService and an authenticated principal.
 */

@ExtendWith(MockitoExtension.class)
class NoteControllerTest {

    @Mock
    private NoteService noteService;

    private NoteController noteController;

    private MockMvc mockMvc;

    // Converts Java objects into JSON request bodies.
    private final ObjectMapper objectMapper = new ObjectMapper();

    // Provides the Jakarta Validator used for @Valid request validation.
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    // Sets an authenticated principal so @AuthenticationPrincipal resolves.
    @BeforeEach
    void setUp() {

        noteController = new NoteController(noteService);

        mockMvc = MockMvcBuilders.standaloneSetup(noteController)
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

    private static final LocalDateTime TIMESTAMP = LocalDateTime.of(2026, 11, 14, 10, 30);

    // Tests that creating a note returns HTTP 201.
    @Test
    void createNoteReturnsCreated() throws Exception {

        NoteRequest request = new NoteRequest();
        request.setTitle("Study Java");
        request.setDescription("Learn Spring Boot");

        NoteResponse response = new NoteResponse(
                1L,
                "Study Java",
                "Learn Spring Boot",
                false,
                false,
                false,
                TIMESTAMP,
                TIMESTAMP,
                null
        );

        when(noteService.createNote(any(NoteRequest.class), eq("hemang@example.com")))
                .thenReturn(response);

        mockMvc.perform(post("/api/notes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Study Java"))
                .andExpect(jsonPath("$.description").value("Learn Spring Boot"));
    }

    // Tests that a blank note title is rejected with HTTP 400.
    @Test
    void createNoteWithBlankTitleReturnsBadRequest() throws Exception {

        NoteRequest request = new NoteRequest();
        request.setTitle("   ");
        request.setDescription("Learn Spring Boot");

        mockMvc.perform(post("/api/notes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    // Tests that retrieving all active notes returns HTTP 200.
    @Test
    void getAllNotesReturnsOk() throws Exception {

        when(noteService.getAllNotes(eq("hemang@example.com")))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/notes"))
                .andExpect(status().isOk());
    }

    // Tests that retrieving a note by id returns HTTP 200.
    @Test
    void getNoteByIdReturnsOk() throws Exception {

        NoteResponse response = new NoteResponse(
                1L, "Study Java", "Learn Spring Boot", false, false, false, TIMESTAMP, TIMESTAMP, null
        );

        when(noteService.getNoteById(1L, "hemang@example.com")).thenReturn(response);

        mockMvc.perform(get("/api/notes/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Study Java"));
    }

    // Tests that updating a note returns HTTP 200.
    @Test
    void updateNoteReturnsOk() throws Exception {

        NoteRequest request = new NoteRequest();
        request.setTitle("Updated title");
        request.setDescription("Updated description");

        NoteResponse response = new NoteResponse(
                1L, "Updated title", "Updated description", false, false, false, TIMESTAMP, TIMESTAMP, null
        );

        when(noteService.updateNote(eq(1L), any(NoteRequest.class), eq("hemang@example.com")))
                .thenReturn(response);

        mockMvc.perform(put("/api/notes/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }

    // Tests that deleting a note returns HTTP 204.
    @Test
    void deleteNoteReturnsNoContent() throws Exception {

        mockMvc.perform(delete("/api/notes/1"))
                .andExpect(status().isNoContent());
    }

    // Tests that pinning a note returns HTTP 200.
    @Test
    void pinNoteReturnsOk() throws Exception {

        NoteResponse response = new NoteResponse(
                1L, "Study Java", "Learn Spring Boot", true, false, false, TIMESTAMP, TIMESTAMP, null
        );

        when(noteService.pinNote(1L, "hemang@example.com")).thenReturn(response);

        mockMvc.perform(patch("/api/notes/1/pin"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pinned").value(true));
    }
}
