package com.fundoonotes.controller;

import com.fundoonotes.redis.RedisService;
import com.fundoonotes.repository.UserRepository;
import com.fundoonotes.security.JwtService;
import com.fundoonotes.service.PasswordResetRateLimitService;
import com.fundoonotes.service.PasswordResetService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PasswordResetController.class)
@AutoConfigureMockMvc(addFilters = false)
class PasswordResetControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PasswordResetService passwordResetService;

    @MockitoBean
    private PasswordResetRateLimitService passwordResetRateLimitService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private RedisService redisService;

    @Test
    void forgotPasswordShouldReturnGenericSuccessMessage() throws Exception {
        mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"user@example.com"}
                                """))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        "If the email is registered, a password reset OTP has been sent."
                ));

        verify(passwordResetRateLimitService).enforceForgotPasswordLimit(
                "user@example.com",
                "127.0.0.1"
        );
        verify(passwordResetService).requestPasswordReset("user@example.com");
    }

    @Test
    void forgotPasswordShouldReturnStandardTooManyRequestsResponse()
            throws Exception {

        doThrow(new ResponseStatusException(
                HttpStatus.TOO_MANY_REQUESTS,
                "Too many password reset requests. Please try again later."
        )).when(passwordResetRateLimitService)
                .enforceForgotPasswordLimit(anyString(), anyString());

        mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"user@example.com"}
                                """))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.status").value(429))
                .andExpect(jsonPath("$.error").value("Too Many Requests"))
                .andExpect(jsonPath("$.message").value(
                        "Too many password reset requests. Please try again later."
                ));

        verifyNoInteractions(passwordResetService);
    }

    @Test
    void forgotPasswordShouldReturnStandardResponseWhenRedisIsUnavailable()
            throws Exception {

        doThrow(new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Password reset is temporarily unavailable"
        )).when(passwordResetRateLimitService)
                .enforceForgotPasswordLimit(anyString(), anyString());

        mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"user@example.com"}
                                """))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.message").value(
                        "Password reset is temporarily unavailable"
                ));

        verifyNoInteractions(passwordResetService);
    }

    @Test
    void forgotPasswordShouldRejectInvalidEmail() throws Exception {
        mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"not-an-email"}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void resetPasswordShouldReturnSuccess() throws Exception {
        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email":"user@example.com",
                                  "otp":"123456",
                                  "newPassword":"NewPassword@123"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(content().string("Password has been reset successfully"));
    }

    @Test
    void resetPasswordShouldReturnBadRequestForServiceFailure() throws Exception {
        doThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid OTP"))
                .when(passwordResetService)
                .resetPassword(anyString(), anyString(), anyString());

        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email":"user@example.com",
                                  "otp":"123456",
                                  "newPassword":"NewPassword@123"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }
}
