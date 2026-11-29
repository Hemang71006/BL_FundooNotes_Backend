package com.fundoonotes.controller;

import com.fundoonotes.dto.request.ResendVerificationRequest;
import com.fundoonotes.dto.request.VerifyEmailRequest;
import com.fundoonotes.service.EmailVerificationService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/*
 * Project Name : Fundoo Notes Backend
 * Description  : Public endpoints for verifying an account and resending links.
 * Author       : Hemang
 * Date         : 29-11-2026
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class EmailVerificationController {

    private final EmailVerificationService emailVerificationService;

    @PostMapping("/verify-email")
    public ResponseEntity<Map<String, String>> verifyEmail(
            @Valid @RequestBody VerifyEmailRequest request) {

        emailVerificationService.verifyEmail(request.getToken());

        return ResponseEntity.ok(
                Map.of("message", "Email verified successfully. You can now log in.")
        );
    }

    @PostMapping("/resend-verification-email")
    public ResponseEntity<Map<String, String>> resendVerificationEmail(
            @Valid @RequestBody ResendVerificationRequest request,
            HttpServletRequest httpServletRequest) {

        emailVerificationService.resendVerificationEmail(
                request.getEmail(),
                httpServletRequest.getRemoteAddr()
        );

        // Intentionally generic so callers cannot enumerate registered accounts.
        return ResponseEntity.ok(
                Map.of("message",
                        "If the account needs verification, a new link has been sent.")
        );
    }
}
