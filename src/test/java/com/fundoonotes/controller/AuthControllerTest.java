package com.fundoonotes.controller;

import com.fundoonotes.dto.request.LoginRequest;
import com.fundoonotes.dto.response.LoginResponse;
import com.fundoonotes.redis.RedisService;
import com.fundoonotes.security.JwtService;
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

import java.time.Duration;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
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
 * Tests the login and logout endpoints with a standalone MockMvc.
 * Verifies successful login responses, rejection of invalid credentials,
 * and Redis-backed token revocation during logout.
 */

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    // Mock authentication service.
    @Mock
    private AuthService authService;

    // Mock JWT service used by the logout endpoint.
    @Mock
    private JwtService jwtService;

    // Mock Redis service used to blacklist revoked tokens.
    @Mock
    private RedisService redisService;

    // MockMvc instance used to call the controller.
    private MockMvc mockMvc;

    // Provides the Jakarta Validator used for @Valid request validation.
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    // Builds the controller with validation support.
    @BeforeEach
    void setUp() {

        AuthController controller =
                new AuthController(authService, jwtService, redisService);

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

    // Tests that logout returns HTTP 204 for a bearer token.
    @Test
    void logoutReturnsNoContentForBearerToken() throws Exception {

        when(jwtService.getRemainingValidity("jwt-token"))
                .thenReturn(Duration.ofMinutes(30));

        mockMvc.perform(post("/api/auth/logout")
                        .header("Authorization", "Bearer jwt-token"))
                .andExpect(status().isNoContent());
    }

    // Tests that logout blacklists the token for its remaining validity.
    @Test
    void logoutBlacklistsTokenForRemainingValidity() throws Exception {

        Duration remaining = Duration.ofMinutes(30);

        when(jwtService.getRemainingValidity("jwt-token"))
                .thenReturn(remaining);

        mockMvc.perform(post("/api/auth/logout")
                        .header("Authorization", "Bearer jwt-token"))
                .andExpect(status().isNoContent());

        verify(redisService).blacklistToken("jwt-token", remaining);
    }

    // Tests that logout rejects a non-bearer authorization header.
    @Test
    void logoutRejectsNonBearerHeader() throws Exception {

        mockMvc.perform(post("/api/auth/logout")
                        .header("Authorization", "Basic dXNlcjpwYXNz"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(jwtService, redisService);
    }

    // Tests that logout rejects a blank authorization header.
    @Test
    void logoutRejectsBlankHeader() throws Exception {

        mockMvc.perform(post("/api/auth/logout")
                        .header("Authorization", ""))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(jwtService, redisService);
    }
}
