
package com.fundoonotes.config;

import com.fundoonotes.controller.AuthController;
import com.fundoonotes.controller.PasswordResetController;
import com.fundoonotes.repository.UserRepository;
import com.fundoonotes.security.JwtAuthenticationFilter;
import com.fundoonotes.security.JwtService;
import com.fundoonotes.service.AuthService;
import com.fundoonotes.service.PasswordResetService;

import com.fundoonotes.dto.request.LoginRequest;
import com.fundoonotes.dto.response.LoginResponse;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Authentication - Security Configuration Tests
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Tests the application's Spring Security configuration.
 * Verifies public login access and protection of secured endpoints.
 */

@WebMvcTest({AuthController.class, PasswordResetController.class})
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
@AutoConfigureMockMvc
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    // Mock the password reset service used by the recovery endpoints.
    @MockitoBean
    private PasswordResetService passwordResetService;

    // Mock the JWT service used internally by the real JWT filter.
    @MockitoBean
    private JwtService jwtService;

    // Mock the repository used internally by the real JWT filter.
    @MockitoBean
    private UserRepository userRepository;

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

    @Test
    void protectedEndpointShouldRejectRequestWithoutToken() throws Exception {

        mockMvc.perform(get("/api/notes"))
                .andExpect(status().isUnauthorized());
    }

    // Tests that a protected endpoint rejects a request with an invalid token.
    @Test
    void protectedEndpointShouldRejectRequestWithInvalidToken() throws Exception {

        mockMvc.perform(get("/api/notes")
                        .header("Authorization", "Bearer invalid-token"))
                .andExpect(status().isUnauthorized());
    }

    // Tests that a protected endpoint rejects a request with a malformed token.
    @Test
    void protectedEndpointShouldRejectRequestWithMalformedToken() throws Exception {

        mockMvc.perform(get("/api/notes")
                        .header("Authorization", "Bearer not-a-jwt"))
                .andExpect(status().isUnauthorized());
    }

    // Tests that another protected endpoint requires authentication.
    @Test
    void userEndpointShouldRequireAuthentication() throws Exception {

        mockMvc.perform(get("/api/users/1"))
                .andExpect(status().isUnauthorized());
    }

    // Tests that the forgot-password endpoint is publicly accessible.
    @Test
    void forgotPasswordEndpointShouldBePublic() throws Exception {

        mockMvc.perform(post("/api/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"hemang@example.com\"}"))
                .andExpect(status().isOk());
    }

    // Tests that the reset-password endpoint is publicly accessible.
    @Test
    void resetPasswordEndpointShouldBePublic() throws Exception {

        mockMvc.perform(post("/api/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"raw-token\",\"newPassword\":\"Password@123\"}"))
                .andExpect(status().isOk());
    }
}
