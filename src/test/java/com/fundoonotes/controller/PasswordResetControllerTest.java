package com.fundoonotes.controller;

import com.fundoonotes.service.PasswordResetRateLimitService;
import com.fundoonotes.service.PasswordResetService;

import jakarta.validation.Validation;
import jakarta.validation.Validator;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.SpringValidatorAdapter;
import org.springframework.web.server.ResponseStatusException;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Password Recovery - Controller Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the OTP-based password recovery endpoints with a standalone MockMvc.
 * Verifies rate limiting before lookup, reset delegation, and request
 * validation for the recovery payloads.
 */

@ExtendWith(MockitoExtension.class)
class PasswordResetControllerTest {

    // Mock password reset service so no database or mail is used.
    @Mock
    private PasswordResetService passwordResetService;

    // Mock rate limiter that guards the forgot-password endpoint.
    @Mock
    private PasswordResetRateLimitService passwordResetRateLimitService;

    // Request object used to provide the caller's remote address.
    private MockHttpServletRequest httpServletRequest;

    // MockMvc instance used to call the controller.
    private MockMvc mockMvc;

    // Provides the Jakarta Validator used for @Valid request validation.
    private final Validator validator =
            Validation.buildDefaultValidatorFactory().getValidator();

    // Builds the controller with validation support and a fixed client IP.
    @BeforeEach
    void setUp() {

        httpServletRequest = new MockHttpServletRequest();
        httpServletRequest.setRemoteAddr("203.0.113.7");

        PasswordResetController controller = new PasswordResetController(
                passwordResetService,
                passwordResetRateLimitService,
                httpServletRequest
        );

        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setValidator(new SpringValidatorAdapter(validator))
                .build();
    }

    // Tests that a valid forgot-password request returns HTTP 200.
    @Test
    void forgotPasswordReturnsOk() throws Exception {

        doNothing().when(passwordResetService)
                .requestPasswordReset("hemang@example.com");

        mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"hemang@example.com\"}"))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        "If the email is registered, a password reset OTP has been sent."));

        verify(passwordResetRateLimitService)
                .enforceForgotPasswordLimit("hemang@example.com", "203.0.113.7");
        verify(passwordResetService).requestPasswordReset("hemang@example.com");
    }

    // Tests that a malformed email is rejected with HTTP 400 before throttling.
    @Test
    void forgotPasswordWithInvalidEmailReturnsBadRequest() throws Exception {

        mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"invalid-email\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(passwordResetRateLimitService, passwordResetService);
    }

    // Tests that a blank email is rejected with HTTP 400.
    @Test
    void forgotPasswordWithBlankEmailReturnsBadRequest() throws Exception {

        mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"   \"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(passwordResetRateLimitService, passwordResetService);
    }

    // Tests that a throttled request never reaches the reset service.
    @Test
    void forgotPasswordRateLimitBlocksRequest() throws Exception {

        doThrow(new ResponseStatusException(
                HttpStatus.TOO_MANY_REQUESTS, "Too many requests"))
                .when(passwordResetRateLimitService)
                .enforceForgotPasswordLimit(anyString(), anyString());

        mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"hemang@example.com\"}"))
                .andExpect(status().isTooManyRequests());

        verifyNoInteractions(passwordResetService);
    }

    // Tests that a valid reset request returns HTTP 200 and a success message.
    @Test
    void resetPasswordReturnsOk() throws Exception {

        doNothing().when(passwordResetService)
                .resetPassword(anyString(), anyString(), anyString());

        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"hemang@example.com\",\"otp\":\"123456\","
                                + "\"newPassword\":\"Password@123\"}"))
                .andExpect(status().isOk())
                .andExpect(content().string("Password has been reset successfully"));

        verify(passwordResetService).resetPassword(
                "hemang@example.com", "123456", "Password@123");
    }

    // Tests that an OTP without six digits is rejected with HTTP 400.
    @Test
    void resetPasswordWithInvalidOtpReturnsBadRequest() throws Exception {

        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"hemang@example.com\",\"otp\":\"12\","
                                + "\"newPassword\":\"Password@123\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(passwordResetService);
    }

    // Tests that a blank OTP is rejected with HTTP 400.
    @Test
    void resetPasswordWithBlankOtpReturnsBadRequest() throws Exception {

        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"hemang@example.com\",\"otp\":\"   \","
                                + "\"newPassword\":\"Password@123\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(passwordResetService);
    }

    // Tests that a short new password is rejected with HTTP 400.
    @Test
    void resetPasswordWithShortPasswordReturnsBadRequest() throws Exception {

        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"hemang@example.com\",\"otp\":\"123456\","
                                + "\"newPassword\":\"short\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(passwordResetService);
    }
}
