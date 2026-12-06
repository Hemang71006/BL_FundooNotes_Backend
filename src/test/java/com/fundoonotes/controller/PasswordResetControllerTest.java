package com.fundoonotes.controller;

import com.fundoonotes.service.PasswordResetService;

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

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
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
 * Verifies forgot-password and reset-password responses, request validation,
 * and delegation to the password reset service.
 */

@ExtendWith(MockitoExtension.class)
class PasswordResetControllerTest {

    // Mock password reset service so no database or mail is used.
    @Mock
    private PasswordResetService passwordResetService;

    // MockMvc instance used to call the controller.
    private MockMvc mockMvc;

    // Provides the Jakarta Validator used for @Valid request validation.
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    // Builds the controller with validation support.
    @BeforeEach
    void setUp() {

        PasswordResetController controller =
                new PasswordResetController(passwordResetService);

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

        verify(passwordResetService).requestPasswordReset("hemang@example.com");
    }

    // Tests that a malformed email is rejected with HTTP 400.
    @Test
    void forgotPasswordWithInvalidEmailReturnsBadRequest() throws Exception {

        mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"invalid-email\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(passwordResetService);
    }

    // Tests that a blank email is rejected with HTTP 400.
    @Test
    void forgotPasswordWithBlankEmailReturnsBadRequest() throws Exception {

        mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"   \"}"))
                .andExpect(status().isBadRequest());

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
