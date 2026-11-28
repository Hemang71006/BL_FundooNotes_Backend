
package com.fundoonotes.service;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Password Recovery - Rate Limiting
 * Author       : Hemang
 * Date         : 28-11-2026
 *
 * Description:
 * Applies Redis-backed throttling to password recovery requests before any
 * user lookup, so registered and unregistered email addresses are treated
 * identically.
 */
public interface PasswordResetRateLimitService {

    void enforceForgotPasswordLimit(String email, String clientIp);
}
