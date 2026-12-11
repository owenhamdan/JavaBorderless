package com.borderless.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

/** Lets the existing HTTP regression suites focus on MVC, validation and persistence. */
@TestConfiguration(proxyBeanMethods = false)
public class UnrestrictedHttpTestConfig {
    @Bean
    @Order(0)
    SecurityFilterChain unrestrictedTestHttp(HttpSecurity http) throws Exception {
        return http.securityMatcher(request -> true)
                .authorizeHttpRequests(authorization -> authorization.anyRequest().permitAll())
                .csrf(csrf -> csrf.disable())
                .build();
    }
}
