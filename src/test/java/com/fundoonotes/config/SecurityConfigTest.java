package com.fundoonotes.config;

import com.fundoonotes.controller.AuthController;
import com.fundoonotes.controller.PasswordResetController;
import com.fundoonotes.dto.request.LoginRequest;
import com.fundoonotes.dto.response.LoginResponse;
import com.fundoonotes.redis.RedisService;
import com.fundoonotes.repository.UserRepository;
import com.fundoonotes.security.JwtAuthenticationFilter;
import com.fundoonotes.security.JwtService;
import com.fundoonotes.service.AuthService;
import com.fundoonotes.service.PasswordResetRateLimitService;
import com.fundoonotes.service.PasswordResetService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Authentication - Security Configuration Tests
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the application's Spring Security configuration.
 * Verifies public authentication endpoints and protection of secured
 * endpoints, including behavior for missing and malformed bearer tokens.
 */

@WebMvcTest({AuthController.class, PasswordResetController.class})
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
@AutoConfigureMockMvc
class SecurityConfigTest {

    // MockMvc used to invoke the endpoints through the security chain.
    @Autowired
    private MockMvc mockMvc;

    // CORS source exposed by the security configuration.
    @Autowired
    private CorsConfigurationSource corsConfigurationSource;

    // Mock authentication service used by the login endpoint.
    @MockitoBean
    private AuthService authService;

    // Mock password reset service used by the recovery endpoints.
    @MockitoBean
    private PasswordResetService passwordResetService;

    // Mock rate limiter required by the forgot-password endpoint.
    @MockitoBean
    private PasswordResetRateLimitService passwordResetRateLimitService;

    // Mock the JWT service used internally by the real JWT filter.
    @MockitoBean
    private JwtService jwtService;

    // Mock the repository used internally by the real JWT filter.
    @MockitoBean
    private UserRepository userRepository;

    // Mock the Redis service used internally by the filter and logout endpoint.
    @MockitoBean
    private RedisService redisService;

    // Tests that the login endpoint is public.
    @Test
    void loginEndpointShouldBePublic() throws Exception {

        LoginResponse response = new LoginResponse(
                "test-jwt-token",
                "Bearer",
                "hemang@example.com",
                "Login successful"
        );

        when(authService.login(any(LoginRequest.class)))
                .thenReturn(response);

        String requestBody = """
                {
                    "email": "hemang@example.com",
                    "password": "Password@123"
                }
                """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk());
    }

    // Tests that the forgot-password endpoint is public.
    @Test
    void forgotPasswordEndpointShouldBePublic() throws Exception {

        doNothing().when(passwordResetService)
                .requestPasswordReset("hemang@example.com");

        mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"hemang@example.com\"}"))
                .andExpect(status().isOk());
    }

    // Tests that the reset-password endpoint is public.
    @Test
    void resetPasswordEndpointShouldBePublic() throws Exception {

        doNothing().when(passwordResetService)
                .resetPassword(any(), any(), any());

        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"hemang@example.com\",\"otp\":\"123456\","
                                + "\"newPassword\":\"Password@123\"}"))
                .andExpect(status().isOk());
    }

    // Tests that protected endpoints reject requests without a token.
    @Test
    void protectedEndpointShouldRejectRequestWithoutToken() throws Exception {

        mockMvc.perform(get("/api/notes"))
                .andExpect(status().isUnauthorized());
    }

    // Tests that protected endpoints reject a malformed bearer token.
    @Test
    void protectedEndpointShouldRejectMalformedToken() throws Exception {

        when(jwtService.extractEmail("not-a-jwt"))
                .thenThrow(new io.jsonwebtoken.MalformedJwtException("bad token"));

        mockMvc.perform(get("/api/notes")
                        .header("Authorization", "Bearer not-a-jwt"))
                .andExpect(status().isUnauthorized());
    }

    // Tests that the CORS source allows the configured React frontend origin.
    @Test
    void corsConfigurationAllowsFrontendOrigin() {

        CorsConfiguration configuration = corsConfigurationSource
                .getCorsConfiguration(new MockHttpServletRequest("GET", "/api/notes"));

        assertNotNull(configuration);
        assertTrue(configuration.getAllowedOrigins()
                .contains("http://localhost:5173"));
    }

    // Tests that the CORS source allows the expected HTTP methods.
    @Test
    void corsConfigurationAllowsExpectedMethods() {

        CorsConfiguration configuration = corsConfigurationSource
                .getCorsConfiguration(new MockHttpServletRequest("GET", "/api/notes"));

        assertTrue(configuration.getAllowedMethods().containsAll(
                java.util.List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")));
    }

    // Tests that the CORS source permits the authorization request header.
    @Test
    void corsConfigurationAllowsAuthorizationHeader() {

        CorsConfiguration configuration = corsConfigurationSource
                .getCorsConfiguration(new MockHttpServletRequest("GET", "/api/notes"));

        assertTrue(configuration.getAllowedHeaders().contains("Authorization"));
    }

    // Tests that credentialed cross-origin requests remain disabled.
    @Test
    void corsConfigurationDisablesCredentials() {

        CorsConfiguration configuration = corsConfigurationSource
                .getCorsConfiguration(new MockHttpServletRequest("GET", "/api/notes"));

        assertFalse(Boolean.TRUE.equals(configuration.getAllowCredentials()));
        assertEquals(Boolean.FALSE, configuration.getAllowCredentials());
    }

    // Tests that a preflight request from the frontend is allowed.
    @Test
    void preflightRequestFromFrontendIsAllowed() throws Exception {

        mockMvc.perform(options("/api/notes")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        "Access-Control-Allow-Origin", "http://localhost:5173"));
    }

    // Tests that a preflight request from an unknown origin is rejected.
    @Test
    void preflightRequestFromUnknownOriginIsRejected() throws Exception {

        mockMvc.perform(options("/api/notes")
                        .header("Origin", "http://evil.example.com")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden());
    }
}
