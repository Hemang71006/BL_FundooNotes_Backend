package com.fundoonotes.controller;

import com.fundoonotes.dto.request.ForgotPasswordRequest;
import com.fundoonotes.dto.request.ResetPasswordRequest;
import com.fundoonotes.service.PasswordResetRateLimitService;
import com.fundoonotes.service.PasswordResetService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class PasswordResetController {

    private final PasswordResetService passwordResetService;
    private final PasswordResetRateLimitService passwordResetRateLimitService;
    private final HttpServletRequest httpServletRequest;

    @PostMapping("/forgot-password")
    public ResponseEntity<String> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request) {

        passwordResetRateLimitService.enforceForgotPasswordLimit(
                request.getEmail(),
                httpServletRequest.getRemoteAddr()
        );

        passwordResetService.requestPasswordReset(
                request.getEmail()
        );

        return ResponseEntity.ok(
                "If the email is registered, a password reset OTP has been sent."
        );
    }

    @PostMapping("/reset-password")
    public ResponseEntity<String> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request) {

        passwordResetService.resetPassword(
                request.getEmail(),
                request.getOtp(),
                request.getNewPassword()
        );

        return ResponseEntity.ok(
                "Password has been reset successfully"
        );
    }
}