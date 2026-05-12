package com.kemaless.core.auth.config;

import com.kemaless.core.auth.security.AdminJwtAuthenticationFilter;
import com.kemaless.core.auth.security.RealmClientJwtAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.security.SecureRandom;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final String ROOT = "ROOT";
    private static final String PLATFORM_ADMIN = "PLATFORM_ADMIN";
    private static final String PLATFORM_AUDITOR = "PLATFORM_AUDITOR";

    private static final String[] PERMIT_ALL = {
            "/api/admin/auth/login",
            "/api/admin/auth/refresh",
            "/api/realms/*/auth/token",
            "/api/realms/*/sso/exchange",
            "/api/realms/*/auth/refresh",
            "/api/realms/*/auth/introspect"
    };

    private static final String[] READ_ONLY_ENDPOINTS = {
    };

    private static final String[] ADMIN_ONLY_ENDPOINTS = {
    };

    private static final String[] ROOT_ONLY_ENDPOINTS = {
    };

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            AdminJwtAuthenticationFilter adminJwtAuthenticationFilter,
            RealmClientJwtAuthenticationFilter realmClientJwtAuthenticationFilter
    ) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, PERMIT_ALL).permitAll()
                        .requestMatchers(ADMIN_ONLY_ENDPOINTS).hasAnyRole(ROOT, PLATFORM_ADMIN)
                        .requestMatchers(ROOT_ONLY_ENDPOINTS).hasRole(ROOT)
                        .requestMatchers(READ_ONLY_ENDPOINTS).hasAnyRole(ROOT, PLATFORM_ADMIN, PLATFORM_AUDITOR)
                        .anyRequest().authenticated()
                )
                .addFilterBefore(realmClientJwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(adminJwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecureRandom secureRandom() {
        return new SecureRandom();
    }
}
