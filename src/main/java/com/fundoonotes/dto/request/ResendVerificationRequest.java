package com.fundoonotes.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/*
 * Project Name : Fundoo Notes Backend
 * Description  : Carries the email address for a verification link resend.
 * Author       : Hemang
 * Date         : 29-11-2026
 */
@Getter
@Setter
@NoArgsConstructor
public class ResendVerificationRequest {

    @NotBlank(message = "Email is required")
    @Email(message = "Please enter a valid email")
    private String email;
}
