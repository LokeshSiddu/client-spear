
package com.clientsphere.backend.config;

import jakarta.servlet.DispatcherType;

import com.clientsphere.backend.service.GoogleOAuth2UserService;
import com.clientsphere.backend.service.GoogleLinkSessionService;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.security.web.SecurityFilterChain;

import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.OAuth2LoginAuthenticationFilter;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;

import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {

        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            GoogleOAuth2UserService googleUserService,
            GoogleLinkSessionService linkSessionService,
            ClientRegistrationRepository registrations)
            throws Exception {

        GoogleAuthorizationRequestResolver resolver =
            new GoogleAuthorizationRequestResolver(
                registrations,
                linkSessionService
            );

        GoogleAuthorizationRequestRepository repository =
            new GoogleAuthorizationRequestRepository();

        http

            // CORS configuration

            .cors(cors -> cors.configurationSource(
                corsConfigurationSource()
            ))

            // Authorization and email verification

            .authorizeHttpRequests(auth -> auth

                .dispatcherTypeMatchers(
                    DispatcherType.ERROR
                ).permitAll()

                // Public authentication endpoints

                .requestMatchers(
                    "/api/auth/register",
                    "/api/auth/login",
                    "/api/auth/csrf",
                    "/oauth2/**",
                    "/login/oauth2/**"
                ).permitAll()

                // Restricted verification endpoints

                .requestMatchers(
                    "/api/auth/verify-email",
                    "/api/auth/resend-otp",
                    "/api/auth/me"
                ).hasAnyRole(
                    "USER",
                    "UNVERIFIED"
                )

                // All CRM features require full user access

                .anyRequest().hasRole("USER")
            )

            // Google OAuth callback filter

            .addFilterBefore(
                new GoogleOAuthCallbackContextFilter(),
                OAuth2LoginAuthenticationFilter.class
            )

            // Google OAuth authentication

            .oauth2Login(oauth -> oauth

                .authorizationEndpoint(endpoint -> endpoint

                    .authorizationRequestResolver(
                        resolver
                    )

                    .authorizationRequestRepository(
                        repository
                    )
                )

                .userInfoEndpoint(info -> info

                    .oidcUserService(
                        googleUserService
                    )
                )

                .defaultSuccessUrl(
                    "http://localhost:5173/dashboard",
                    true
                )

                .failureHandler(
                    (request, response, exception) -> {

                        String error = "google";

                        if (exception instanceof
                                OAuth2AuthenticationException
                                oauthError) {

                            String code = oauthError
                                .getError()
                                .getErrorCode();

                            error = switch (code) {

                                case "account_link_required" ->
                                    "account_link_required";

                                case "email_mismatch" ->
                                    "email_mismatch";

                                case "account_already_linked" ->
                                    "account_already_linked";

                                case "link_request_expired" ->
                                    "link_request_expired";

                                case "google_account_already_used" ->
                                    "google_account_already_used";

                                default -> "google";
                            };
                        }

                        linkSessionService.clearLinkRequest(
                            request.getSession(false)
                        );

                        response.sendRedirect(
                            "http://localhost:5173/login?error="
                            + error
                        );
                    }
                )
            )

            // Authentication and authorization errors

            .exceptionHandling(exception -> exception

                .authenticationEntryPoint(
                    (request, response, authException) -> {

                        response.setStatus(401);
                    }
                )

                .accessDeniedHandler(
                    (request, response, accessDeniedException) -> {

                        response.setStatus(403);
                    }
                )
            );

        return http.build();
    }

    // CORS configuration

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {

        CorsConfiguration config =
            new CorsConfiguration();

        config.setAllowedOrigins(
            List.of("http://localhost:5173")
        );

        config.setAllowedMethods(
            List.of(
                "GET",
                "POST",
                "PUT",
                "PATCH",
                "DELETE",
                "OPTIONS"
            )
        );

        config.setAllowedHeaders(
            List.of("*")
        );

        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source =
            new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration(
            "/**",
            config
        );

        return source;
    }
}
