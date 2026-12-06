package com.fundoonotes.controller;

import com.fundoonotes.dto.request.LoginRequest;
import com.fundoonotes.dto.response.LoginResponse;
import com.fundoonotes.service.AuthService;

import jakarta.validation.Validation;
import jakarta.validation.Validator;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.SpringValidatorAdapter;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Authentication - Controller Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the login endpoint with a standalone MockMvc.
 * Verifies successful login responses and rejection of invalid credentials
 * before the authentication service is called.
 */

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    // Mock authentication service.
    @Mock
    private AuthService authService;

    // MockMvc instance used to call the controller.
    private MockMvc mockMvc;

    // Provides the Jakarta Validator used for @Valid request validation.
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    // Builds the controller with validation support.
    @BeforeEach
    void setUp() {

        AuthController controller = new AuthController(authService);

        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setValidator(new SpringValidatorAdapter(validator))
                .build();
    }

    // Tests that valid credentials return a token payload.
    @Test
    void loginReturnsTokenForValidCredentials() throws Exception {

        when(authService.login(any(LoginRequest.class))).thenReturn(
                new LoginResponse("jwt-token", "Bearer",
                        "hemang@example.com", "Login successful"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"hemang@example.com\",\"password\":\"Password@123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt-token"))
                .andExpect(jsonPath("$.email").value("hemang@example.com"));
    }

    // Tests that a malformed email is rejected with HTTP 400.
    @Test
    void loginRejectsMalformedEmail() throws Exception {

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"not-an-email\",\"password\":\"Password@123\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(authService);
    }

    // Tests that a blank password is rejected with HTTP 400.
    @Test
    void loginRejectsBlankPassword() throws Exception {

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"hemang@example.com\",\"password\":\"   \"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(authService);
    }

    // Tests that a missing email is rejected with HTTP 400.
    @Test
    void loginRejectsMissingEmail() throws Exception {

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"Password@123\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(authService);
    }

    // Tests that a malformed JSON body is rejected with HTTP 400.
    @Test
    void loginRejectsMalformedJson() throws Exception {

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{not-json}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(authService);
    }
}
