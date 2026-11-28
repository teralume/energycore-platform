package com.teralume.energycore.shared.infrastructure.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.teralume.energycore.iam.infrastructure.security.JwtAuthenticationFilter;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationFilter jwtAuthenticationFilter
    ) throws Exception {
        var paths = PathPatternRequestMatcher.withDefaults();
        var publicAuth = new OrRequestMatcher(
                paths.matcher(HttpMethod.POST, "/api/v1/auth/sign-in"),
                paths.matcher(HttpMethod.POST, "/api/v1/auth/sign-up"),
                paths.matcher(HttpMethod.POST, "/api/v1/auth/recover-password"),
                paths.matcher(HttpMethod.POST, "/api/v1/auth/reset-password"),
                paths.matcher(HttpMethod.POST, "/api/v1/auth/sign-out")
        );
        RequestMatcher requiresCsrfToken = request -> {
            if (!CsrfFilter.DEFAULT_CSRF_MATCHER.matches(request)) {
                return false;
            }
            // Authentication is stateless. Bearer credentials are supplied explicitly by the client.
            String header = request.getHeader(HttpHeaders.AUTHORIZATION);
            if (header != null && header.startsWith("Bearer ") && header.length() > 7) {
                return false;
            }
            // Anonymous bootstrap calls accept JSON. Browser forms carrying cookies still need a token.
            String contentType = request.getContentType();
            boolean json = contentType != null
                    && MediaType.APPLICATION_JSON_VALUE.equalsIgnoreCase(contentType.split(";", 2)[0].trim());
            return !publicAuth.matches(request) || (request.getCookies() != null && !json);
        };
        return http
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(csrf -> csrf.requireCsrfProtectionMatcher(requiresCsrfToken))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(publicAuth).permitAll()
                        .requestMatchers(
                                "/",
                                "/health",
                                "/api/v1/health",
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/v3/api-docs",
                                "/v3/api-docs/**",
                                "/api/v1/auth/me"
                        ).permitAll()
                        .anyRequest().authenticated()
                )
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
