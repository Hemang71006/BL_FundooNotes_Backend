
package com.fundoonotes.config;

import com.fundoonotes.security.JwtAuthenticationFilter;
import com.fundoonotes.security.SecurityErrorResponseWriter;

import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import tools.jackson.databind.ObjectMapper;

import java.util.Arrays;
import java.util.List;

/**
 * Project Name : Fundoo Notes Backend
 * Module       : Authentication - Security Configuration
 * Author       : Hemang
 * Date         : 14-11-2026
 *
 * Description:
 * Configures Spring Security for the Fundoo Notes application.
 * Allows public registration and login while protecting other API endpoints.
 * Configures stateless authentication using JWT tokens.
 */

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private static final String DEFAULT_LOCAL_ORIGIN = "http://localhost:5173";

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final ObjectMapper objectMapper;

    @Value("${app.cors.allowed-origins:http://localhost:5173}")
    private String allowedOrigins;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        http
                // Disable CSRF because this application uses stateless JWT authentication.
                .csrf(csrf -> csrf.disable())

                // Enable CORS for the React frontend and process preflight requests.
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))

                // Allow registration and login without authentication.
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/users/register",
                                "/api/auth/login",
                                "/api/auth/forgot-password",
                                "/api/auth/reset-password",
                                "/api/auth/verify-email",
                                "/api/auth/resend-verification-email"
                        ).permitAll()
                        .anyRequest().authenticated()
                )

                // Do not create or use HTTP sessions.
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )

                // Disable browser-based authentication.
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())

                // Return standard API error bodies for security-generated 401/403 responses.
                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint(
                                SecurityErrorResponseWriter
                                        .authenticationEntryPoint(objectMapper)
                        )
                        .accessDeniedHandler(
                                SecurityErrorResponseWriter
                                        .accessDeniedHandler(objectMapper)
                        )
                )

                // Execute JWT validation before the username/password authentication filter.
                .addFilterBefore(
                        jwtAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class
                );

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {

        List<String> configuredOrigins = Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(origin -> !origin.isEmpty())
                .toList();

        if (configuredOrigins.isEmpty()) {
            configuredOrigins = List.of(DEFAULT_LOCAL_ORIGIN);
        }

        if (configuredOrigins.stream()
                .anyMatch(origin -> origin.contains("*"))) {
            throw new IllegalArgumentException(
                    "Wildcard CORS origins are not allowed"
            );
        }

        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(configuredOrigins);
        configuration.setAllowedMethods(List.of(
                "GET",
                "POST",
                "PUT",
                "PATCH",
                "DELETE",
                "OPTIONS"
        ));
        configuration.setAllowedHeaders(List.of(
                "Authorization",
                "Content-Type",
                "Accept"
        ));
        configuration.setAllowCredentials(false);

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
