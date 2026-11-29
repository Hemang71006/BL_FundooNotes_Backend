package com.fundoonotes.service;

import com.fundoonotes.entity.User;

/*
 * Project Name : Fundoo Notes Backend
 * Description  : Handles email verification token issuance, verification and resends.
 * Author       : Hemang
 * Date         : 29-11-2026
 */
public interface EmailVerificationService {

    void sendVerificationEmail(User user);

    void verifyEmail(String token);

    void resendVerificationEmail(String email, String clientIp);
}
