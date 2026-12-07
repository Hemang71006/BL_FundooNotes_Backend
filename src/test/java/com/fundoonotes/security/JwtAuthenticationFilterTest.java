
package com.fundoonotes.security;

import com.fundoonotes.entity.User;
import com.fundoonotes.redis.RedisService;
import com.fundoonotes.repository.UserRepository;

import jakarta.servlet.FilterChain;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Authentication - JWT Filter Tests
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests JWT authentication filter behavior.
 * Verifies missing tokens, valid tokens, and invalid tokens.
 */

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    private JwtService jwtService;

    @Mock
    private UserRepository userRepository;

    @Mock
    private RedisService redisService;

    // Real mapper used when the filter writes a standard security error body.
    private final ObjectMapper objectMapper =
            JsonMapper.builder().findAndAddModules().build();

    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
        jwtAuthenticationFilter = new JwtAuthenticationFilter(
                jwtService, userRepository, redisService, objectMapper);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void shouldContinueWithoutAuthenticationWhenTokenIsMissing() throws Exception {

        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        FilterChain filterChain = (servletRequest, servletResponse) -> {
            // Confirms that the request continues through the filter chain.
        };

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verifyNoInteractions(jwtService, userRepository);
    }

    @Test
    void shouldAuthenticateUserWhenTokenIsValid() throws Exception {

        String token = "valid-test-token";
        String email = "hemang@example.com";

        User user = new User();
        user.setEmail(email);
        user.setPassword("encoded-password");

        when(jwtService.extractEmail(token)).thenReturn(email);
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(user));
        when(jwtService.isTokenValid(token, email)).thenReturn(true);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);

        MockHttpServletResponse response = new MockHttpServletResponse();

        FilterChain filterChain = (servletRequest, servletResponse) -> {
            // Confirms that the request continues after token validation.
        };

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        assertNotNull(authentication);
        assertTrue(authentication.isAuthenticated());

        verify(jwtService).extractEmail(token);
        verify(userRepository).findByEmail(email);
        verify(jwtService).isTokenValid(token, email);
    }

    @Test
    void shouldNotAuthenticateUserWhenTokenIsInvalid() throws Exception {

        String token = "invalid-test-token";
        String email = "hemang@example.com";

        User user = new User();
        user.setEmail(email);
        user.setPassword("encoded-password");

        when(jwtService.extractEmail(token)).thenReturn(email);
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(user));
        when(jwtService.isTokenValid(token, email)).thenReturn(false);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);

        MockHttpServletResponse response = new MockHttpServletResponse();

        FilterChain filterChain = (servletRequest, servletResponse) -> {
            // Confirms that the filter chain continues without authentication.
        };

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void shouldNotAuthenticateWhenTokenCannotBeParsed() throws Exception {

        String token = "malformed-test-token";

        when(jwtService.extractEmail(token))
                .thenThrow(new IllegalArgumentException("Invalid token"));

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);

        MockHttpServletResponse response = new MockHttpServletResponse();

        FilterChain filterChain = (servletRequest, servletResponse) -> {
            // Confirms that the request continues after the invalid token is ignored.
        };

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void shouldIgnoreNonBearerAuthorizationHeader() throws Exception {

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Basic dXNlcjpwYXNz");

        MockHttpServletResponse response = new MockHttpServletResponse();

        FilterChain filterChain = (servletRequest, servletResponse) -> {
            // Confirms that non-bearer requests continue unauthenticated.
        };

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verifyNoInteractions(jwtService, userRepository);
    }

    @Test
    void shouldNotAuthenticateWhenUserNoLongerExists() throws Exception {

        String token = "valid-test-token";
        String email = "missing@example.com";

        when(jwtService.extractEmail(token)).thenReturn(email);
        when(userRepository.findByEmail(email)).thenReturn(Optional.empty());

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);

        MockHttpServletResponse response = new MockHttpServletResponse();

        FilterChain filterChain = (servletRequest, servletResponse) -> {
            // Confirms that the request continues when the user is absent.
        };

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(userRepository).findByEmail(email);
    }

    @Test
    void shouldRejectBlacklistedTokenWithoutContinuingChain() throws Exception {

        String token = "revoked-token";

        when(redisService.isTokenBlacklisted(token)).thenReturn(true);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);

        MockHttpServletResponse response = new MockHttpServletResponse();

        AtomicBoolean chainInvoked = new AtomicBoolean(false);

        FilterChain filterChain = (servletRequest, servletResponse) ->
                chainInvoked.set(true);

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        assertEquals(401, response.getStatus());
        assertFalse(chainInvoked.get());
        assertNull(SecurityContextHolder.getContext().getAuthentication());

        // A revoked token must never be parsed for a user identity.
        verify(jwtService, never()).extractEmail(anyString());
    }

    @Test
    void shouldCheckBlacklistForBearerToken() throws Exception {

        String token = "valid-test-token";
        String email = "hemang@example.com";

        User user = new User();
        user.setEmail(email);
        user.setPassword("encoded-password");

        when(jwtService.extractEmail(token)).thenReturn(email);
        when(userRepository.findByEmail(email)).thenReturn(Optional.of(user));
        when(jwtService.isTokenValid(token, email)).thenReturn(true);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);

        MockHttpServletResponse response = new MockHttpServletResponse();

        FilterChain filterChain = (servletRequest, servletResponse) -> {
            // Confirms that the request continues after the blacklist check.
        };

        jwtAuthenticationFilter.doFilter(request, response, filterChain);

        verify(redisService).isTokenBlacklisted(token);
    }
}
