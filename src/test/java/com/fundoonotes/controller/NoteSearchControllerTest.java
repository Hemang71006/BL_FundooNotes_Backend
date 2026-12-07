package com.fundoonotes.controller;

import com.fundoonotes.dto.response.NoteResponse;
import com.fundoonotes.service.NoteSearchService;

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

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Note Search - Controller Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the NoteSearchController search endpoint.
 * Verifies keyword, label, and status query parameters are forwarded to the
 * search service and that matching notes are returned as HTTP 200.
 */

@ExtendWith(MockitoExtension.class)
class NoteSearchControllerTest {

    private static final LocalDateTime TIMESTAMP = LocalDateTime.of(2026, 11, 14, 10, 30);

    // Mocks the search service so no database access is required.
    @Mock
    private NoteSearchService noteSearchService;

    private MockMvc mockMvc;

    // Builds the controller and registers an authenticated principal.
    @BeforeEach
    void setUp() {

        NoteSearchController controller = new NoteSearchController(noteSearchService);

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

    // Tests that searching by keyword returns HTTP 200.
    @Test
    void searchByKeywordReturnsOk() throws Exception {

        NoteResponse note = new NoteResponse(
                1L, "Study Java", "Learn Spring Boot", false, false, false, TIMESTAMP, TIMESTAMP, null
        );

        when(noteSearchService.searchNotes("Java", null, null, "hemang@example.com"))
                .thenReturn(List.of(note));

        mockMvc.perform(get("/api/notes/search").param("keyword", "Java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Study Java"));
    }

    // Tests that searching by label id forwards the label filter.
    @Test
    void searchByLabelIdReturnsOk() throws Exception {

        when(noteSearchService.searchNotes(null, 5L, null, "hemang@example.com"))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/notes/search").param("labelId", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        verify(noteSearchService).searchNotes(null, 5L, null, "hemang@example.com");
    }

    // Tests that searching by status forwards the status filter.
    @Test
    void searchByStatusReturnsOk() throws Exception {

        when(noteSearchService.searchNotes(null, null, "ARCHIVED", "hemang@example.com"))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/notes/search").param("status", "ARCHIVED"))
                .andExpect(status().isOk());

        verify(noteSearchService).searchNotes(null, null, "ARCHIVED", "hemang@example.com");
    }

    // Tests that searching with no parameters forwards null filters.
    @Test
    void searchWithoutParametersForwardsNullFilters() throws Exception {

        when(noteSearchService.searchNotes(isNull(), isNull(), isNull(), eq("hemang@example.com")))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/notes/search"))
                .andExpect(status().isOk());

        verify(noteSearchService).searchNotes(null, null, null, "hemang@example.com");
    }

    // Tests that multiple query parameters are forwarded together.
    @Test
    void searchWithCombinedFiltersReturnsOk() throws Exception {

        NoteResponse note = new NoteResponse(
                2L, "Pinned note", "Body", true, false, false, TIMESTAMP, TIMESTAMP, null
        );

        when(noteSearchService.searchNotes("note", 3L, "PINNED", "hemang@example.com"))
                .thenReturn(List.of(note));

        mockMvc.perform(get("/api/notes/search")
                        .param("keyword", "note")
                        .param("labelId", "3")
                        .param("status", "PINNED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].pinned").value(true));
    }
}
