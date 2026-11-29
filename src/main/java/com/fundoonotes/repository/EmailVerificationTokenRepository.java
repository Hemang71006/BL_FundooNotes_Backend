package com.fundoonotes.repository;

import com.fundoonotes.entity.EmailVerificationToken;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/*
 * Project Name : Fundoo Notes Backend
 * Description  : Database access for hashed email verification tokens.
 * Author       : Hemang
 * Date         : 29-11-2026
 */
public interface EmailVerificationTokenRepository
        extends JpaRepository<EmailVerificationToken, Long> {

    Optional<EmailVerificationToken> findByTokenHash(String tokenHash);

    void deleteAllByUser_Id(Long userId);
}
