package com.fundoonotes;

import com.fundoonotes.config.SecurityConfig;
import com.fundoonotes.repository.UserRepository;
import com.fundoonotes.security.JwtService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Application - Context Tests
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Verifies that the Spring application context loads successfully
 * and that the core infrastructure beans are registered.
 * Provides a smoke test for the overall backend wiring.
 */

@SpringBootTest(properties = {
        // Provide test-only mail settings so the context does not depend on .env values.
        "spring.mail.host=localhost",
        "spring.mail.port=2525",
        "spring.mail.username=test@example.com",
        "spring.mail.password=test-password",
        "app.mail.from=no-reply@fundoonotes.test"
})
class FundooNotesBackendApplicationTests {

    // Injects the user repository bean to confirm it is registered.
    @Autowired
    private UserRepository userRepository;

    // Injects the password encoder bean to confirm it is registered.
    @Autowired
    private PasswordEncoder passwordEncoder;

    // Injects the JWT service bean to confirm it is registered.
    @Autowired
    private JwtService jwtService;

    // Injects the security config bean to confirm it is registered.
    @Autowired
    private SecurityConfig securityConfig;

    // Verifies that the Spring application context starts without errors.
    @Test
    void contextLoads() {
    }

    // Verifies that the UserRepository bean is loaded in the context.
    @Test
    void userRepositoryBeanIsLoaded() {

        assertNotNull(userRepository);
    }

    // Verifies that the PasswordEncoder bean is loaded in the context.
    @Test
    void passwordEncoderBeanIsLoaded() {

        assertNotNull(passwordEncoder);
    }

    // Verifies that the JwtService bean is loaded in the context.
    @Test
    void jwtServiceBeanIsLoaded() {

        assertNotNull(jwtService);
    }

    // Verifies that the SecurityConfig bean is loaded in the context.
    @Test
    void securityConfigBeanIsLoaded() {

        assertNotNull(securityConfig);
    }
}
