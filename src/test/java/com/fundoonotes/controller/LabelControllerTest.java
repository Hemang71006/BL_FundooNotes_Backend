package com.fundoonotes.controller;

import com.fundoonotes.dto.request.LabelRequest;
import com.fundoonotes.dto.response.LabelResponse;
import com.fundoonotes.service.LabelService;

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

import tools.jackson.databind.ObjectMapper;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Label Management - Controller Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the LabelController REST endpoints using a standalone MockMvc setup.
 * Verifies label creation, listing, update, deletion, and request validation
 * with a mocked LabelService and an authenticated principal.
 */

@ExtendWith(MockitoExtension.class)
class LabelControllerTest {

    // Mocks the label service so no database access is required.
    @Mock
    private LabelService labelService;

    private LabelController labelController;

    private MockMvc mockMvc;

    // Converts Java objects into JSON request bodies.
    private final ObjectMapper objectMapper = new ObjectMapper();

    // Provides the Jakarta Validator used for @Valid request validation.
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    // Builds the controller and registers an authenticated principal.
    @BeforeEach
    void setUp() {

        labelController = new LabelController(labelService);

        mockMvc = MockMvcBuilders.standaloneSetup(labelController)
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

    // Tests that creating a label returns HTTP 201 with the created label.
    @Test
    void createLabelReturnsCreated() throws Exception {

        LabelRequest request = new LabelRequest();
        request.setName("Work");
        request.setColor("#ff0000");

        LabelResponse response = new LabelResponse(1L, "Work", "#ff0000");

        when(labelService.createLabel(any(LabelRequest.class), eq("hemang@example.com")))
                .thenReturn(response);

        mockMvc.perform(post("/api/labels")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Work"))
                .andExpect(jsonPath("$.color").value("#ff0000"));
    }

    // Tests that a blank label name is rejected with HTTP 400.
    @Test
    void createLabelWithBlankNameReturnsBadRequest() throws Exception {

        LabelRequest request = new LabelRequest();
        request.setName("   ");

        mockMvc.perform(post("/api/labels")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    // Tests that a label name over fifty characters is rejected.
    @Test
    void createLabelWithTooLongNameReturnsBadRequest() throws Exception {

        LabelRequest request = new LabelRequest();
        request.setName("A".repeat(51));

        mockMvc.perform(post("/api/labels")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    // Tests that listing labels returns HTTP 200 and the label array.
    @Test
    void getAllLabelsReturnsOk() throws Exception {

        when(labelService.getAllLabels(eq("hemang@example.com")))
                .thenReturn(List.of(new LabelResponse(1L, "Work", "#ff0000")));

        mockMvc.perform(get("/api/labels"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Work"));
    }

    // Tests that updating a label returns HTTP 200 with the updated label.
    @Test
    void updateLabelReturnsOk() throws Exception {

        LabelRequest request = new LabelRequest();
        request.setName("Personal");

        when(labelService.updateLabel(eq(1L), any(LabelRequest.class), eq("hemang@example.com")))
                .thenReturn(new LabelResponse(1L, "Personal", null));

        mockMvc.perform(put("/api/labels/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Personal"));
    }

    // Tests that deleting a label returns HTTP 204 and calls the service.
    @Test
    void deleteLabelReturnsNoContent() throws Exception {

        mockMvc.perform(delete("/api/labels/1"))
                .andExpect(status().isNoContent());

        verify(labelService).deleteLabel(1L, "hemang@example.com");
    }
}
