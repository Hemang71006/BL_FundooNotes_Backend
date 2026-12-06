package com.fundoonotes.controller;

import com.fundoonotes.dto.request.ResendVerificationRequest;
import com.fundoonotes.dto.request.VerifyEmailRequest;
import com.fundoonotes.redis.RedisService;
import com.fundoonotes.repository.UserRepository;
import com.fundoonotes.security.JwtService;
import com.fundoonotes.service.EmailVerificationService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import tools.jackson.databind.ObjectMapper;

import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Account Email Verification - Controller Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the public verification and resend endpoints with a web slice.
 * Verifies successful delegation to the service, generic success messages,
 * and rejection of blank or malformed request payloads.
 */

@WebMvcTest(EmailVerificationController.class)
class EmailVerificationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private EmailVerificationService emailVerificationService;

    @MockitoBean
    private RedisService redisService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserRepository userRepository;

    @Test
    void verifyEmailAcceptsValidToken() throws Exception {
        VerifyEmailRequest request = new VerifyEmailRequest();
        request.setToken("a-valid-token");

        mockMvc.perform(post("/api/auth/verify-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value(
                        "Email verified successfully. You can now log in."
                ));

        verify(emailVerificationService).verifyEmail("a-valid-token");
    }

    @Test
    void verifyEmailRejectsBlankToken() throws Exception {
        VerifyEmailRequest request = new VerifyEmailRequest();
        request.setToken(" ");

        mockMvc.perform(post("/api/auth/verify-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void resendReturnsGenericSuccessMessage() throws Exception {
        ResendVerificationRequest request = new ResendVerificationRequest();
        request.setEmail("hemang@example.com");

        mockMvc.perform(post("/api/auth/resend-verification-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value(
                        "If the account needs verification, a new link has been sent."
                ));

        verify(emailVerificationService).resendVerificationEmail(
                "hemang@example.com",
                "127.0.0.1"
        );
    }

    @Test
    void resendRejectsInvalidEmail() throws Exception {
        ResendVerificationRequest request = new ResendVerificationRequest();
        request.setEmail("not-an-email");

        mockMvc.perform(post("/api/auth/resend-verification-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    // Tests that a verify request without a token body is rejected.
    @Test
    void verifyEmailRejectsMissingTokenBody() throws Exception {

        mockMvc.perform(post("/api/auth/verify-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    // Tests that a resend request with a blank email is rejected.
    @Test
    void resendRejectsBlankEmail() throws Exception {

        mockMvc.perform(post("/api/auth/resend-verification-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"   \"}"))
                .andExpect(status().isBadRequest());
    }
}
