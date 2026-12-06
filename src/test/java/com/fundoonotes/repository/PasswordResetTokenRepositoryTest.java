package com.fundoonotes.repository;

import com.fundoonotes.entity.PasswordResetToken;
import com.fundoonotes.entity.User;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Password Recovery - Token Repository Test
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests database operations provided by PasswordResetTokenRepository.
 * Covers token persistence, hashed lookup, creation timestamps, and deletion
 * of tokens scoped to a user.
 */

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class PasswordResetTokenRepositoryTest {

    // Injects the repository under test.
    @Autowired
    private PasswordResetTokenRepository tokenRepository;

    // Injects the user repository to create token owners.
    @Autowired
    private UserRepository userRepository;

    // Creates and persists a user that can own reset tokens.
    private User createUser(String email) {

        User user = new User();
        user.setFirstName("Hemang");
        user.setLastName("Shah");
        user.setEmail(email);
        user.setPassword("encoded-password");
        return userRepository.save(user);
    }

    // Creates and persists a reset token for the given user.
    private PasswordResetToken createToken(User user, String hash) {

        PasswordResetToken token = new PasswordResetToken();
        token.setTokenHash(hash);
        token.setUser(user);
        token.setExpiresAt(LocalDateTime.now().plusMinutes(15));
        token.setUsed(false);
        return tokenRepository.save(token);
    }

    // Tests that a token is persisted with its id, hash, and owner.
    @Test
    void saveTokenPersistsFields() {

        User user = createUser("tokenowner1@example.com");

        PasswordResetToken saved = createToken(user, "hash-one");

        assertNotNull(saved.getId());
        assertEquals("hash-one", saved.getTokenHash());
        assertEquals(user.getId(), saved.getUser().getId());
        assertFalse(saved.isUsed());
        assertNotNull(saved.getCreatedAt());
    }

    // Tests that a token can be found by its hash.
    @Test
    void findByTokenHashReturnsToken() {

        User user = createUser("tokenowner2@example.com");
        createToken(user, "hash-two");

        Optional<PasswordResetToken> found = tokenRepository.findByTokenHash("hash-two");

        assertTrue(found.isPresent());
        assertEquals("hash-two", found.get().getTokenHash());
    }

    // Tests that an unknown hash returns an empty result.
    @Test
    void findByTokenHashReturnsEmptyForUnknownHash() {

        Optional<PasswordResetToken> found = tokenRepository.findByTokenHash("missing-hash");

        assertTrue(found.isEmpty());
    }

    // Tests that deleting all tokens for a user removes them.
    @Test
    void deleteAllByUser_IdRemovesTokensForUser() {

        User user = createUser("tokenowner3@example.com");
        createToken(user, "hash-three-a");
        createToken(user, "hash-three-b");

        tokenRepository.deleteAllByUser_Id(user.getId());
        tokenRepository.flush();

        assertTrue(tokenRepository.findByTokenHash("hash-three-a").isEmpty());
        assertTrue(tokenRepository.findByTokenHash("hash-three-b").isEmpty());
    }

    // Tests that deletion by user id leaves other users' tokens intact.
    @Test
    void deleteAllByUser_IdKeepsOtherUsersTokens() {

        User owner = createUser("tokenowner4@example.com");
        User other = createUser("tokenother4@example.com");
        createToken(owner, "hash-four-owner");
        createToken(other, "hash-four-other");

        tokenRepository.deleteAllByUser_Id(owner.getId());
        tokenRepository.flush();

        assertTrue(tokenRepository.findByTokenHash("hash-four-owner").isEmpty());
        assertTrue(tokenRepository.findByTokenHash("hash-four-other").isPresent());
    }

    // Tests that the pre-persist callback populates the creation timestamp.
    @Test
    void saveTokenSetsCreatedAt() {

        User user = createUser("tokenowner5@example.com");

        PasswordResetToken saved = createToken(user, "hash-five");

        assertNotNull(saved.getCreatedAt());
        assertTrue(saved.getCreatedAt().isBefore(LocalDateTime.now().plusSeconds(1)));
    }
}
