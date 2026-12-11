package com.borderless.config;

import com.borderless.dto.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.time.Instant;
import java.util.List;

@Configuration
public class SecurityConfig {
    @Bean
    @Order(1)
    SecurityFilterChain apiSecurity(HttpSecurity http, ObjectMapper json) throws Exception {
        AuthenticationEntryPoint challenge = (request, response, ex) -> {
            response.setHeader("WWW-Authenticate", "Basic realm=\"Borderless\"");
            writeError(json, request, response, HttpStatus.UNAUTHORIZED,
                    "Valid Borderless credentials are required.");
        };
        return http.securityMatcher("/api", "/api/**")
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // The API is stateless and its POST endpoints require an application/json body.
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(authorization -> authorization
                        .requestMatchers(HttpMethod.POST, "/api/candidates").hasRole("CANDIDATE")
                        .requestMatchers(HttpMethod.POST, "/api/jobs").hasRole("EMPLOYER")
                        .anyRequest().authenticated())
                .httpBasic(basic -> basic.authenticationEntryPoint(challenge))
                .exceptionHandling(errors -> errors.authenticationEntryPoint(challenge)
                        .accessDeniedHandler((request, response, ex) ->
                                writeError(json, request, response, HttpStatus.FORBIDDEN,
                                        "Your Borderless role cannot perform this action.")))
                .build();
    }

    @Bean
    @Order(2)
    SecurityFilterChain browserSecurity(HttpSecurity http) throws Exception {
        return http.authorizeHttpRequests(authorization -> authorization
                        .requestMatchers("/login", "/css/**", "/favicon.svg", "/error", "/forbidden").permitAll()
                        .requestMatchers(HttpMethod.GET, "/candidates/new").hasRole("CANDIDATE")
                        .requestMatchers(HttpMethod.POST, "/candidates").hasRole("CANDIDATE")
                        .requestMatchers(HttpMethod.GET, "/jobs/new").hasRole("EMPLOYER")
                        .requestMatchers(HttpMethod.POST, "/jobs").hasRole("EMPLOYER")
                        .anyRequest().authenticated())
                .formLogin(login -> login.loginPage("/login").permitAll())
                .logout(logout -> logout.logoutSuccessUrl("/login?logout"))
                .exceptionHandling(errors -> errors.accessDeniedPage("/forbidden"))
                .build();
    }

    @Bean
    UserDetailsService demoUsers(
            @Value("${borderless.demo.candidate-password:candidate-demo}") String candidatePassword,
            @Value("${borderless.demo.employer-password:employer-demo}") String employerPassword,
            @Value("${borderless.demo.reviewer-password:reviewer-demo}") String reviewerPassword) {
        PasswordEncoder encoder = PasswordEncoderFactories.createDelegatingPasswordEncoder();
        return new InMemoryUserDetailsManager(
                User.withUsername("candidate").password(encoder.encode(candidatePassword)).roles("CANDIDATE").build(),
                User.withUsername("employer").password(encoder.encode(employerPassword)).roles("EMPLOYER").build(),
                User.withUsername("reviewer").password(encoder.encode(reviewerPassword)).roles("REVIEWER").build());
    }

    private static void writeError(ObjectMapper json, HttpServletRequest request, HttpServletResponse response,
                                   HttpStatus status, String message) throws IOException {
        response.setStatus(status.value());
        response.setContentType("application/json");
        json.writeValue(response.getOutputStream(), new ErrorResponse(
                Instant.now(), status.value(), status.getReasonPhrase(), message,
                request.getRequestURI(), List.of()));
    }
}
