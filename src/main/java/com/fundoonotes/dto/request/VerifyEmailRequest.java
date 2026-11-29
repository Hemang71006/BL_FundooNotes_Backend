package com.fundoonotes.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/*
 * Project Name : Fundoo Notes Backend
 * Description  : Carries the single-use email verification token from the client.
 * Author       : Hemang
 * Date         : 29-11-2026
 */
@Getter
@Setter
@NoArgsConstructor
public class VerifyEmailRequest {

    @NotBlank(message = "Verification token is required")
    private String token;
}
