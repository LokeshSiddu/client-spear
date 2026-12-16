
package com.clientsphere.backend.controller;

import com.clientsphere.backend.dto.RegisterRequest;
import com.clientsphere.backend.dto.LoginRequest;

import com.clientsphere.backend.service.AuthService;
import com.clientsphere.backend.service.RegistrationVerificationService;

import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;

import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.HashMap;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    private final RegistrationVerificationService
            registrationVerificationService;

    public AuthController(
            AuthService authService,
            RegistrationVerificationService
                    registrationVerificationService) {

        this.authService = authService;

        this.registrationVerificationService =
                registrationVerificationService;
    }

    // CSRF security token

    @GetMapping("/csrf")
    public CsrfToken csrf(CsrfToken token) {

        return token;
    }

    // Registration API

    @PostMapping("/register")
    public ResponseEntity<?> register(
            @Valid @RequestBody RegisterRequest request) {

        authService.register(request);

        boolean otpSent = registrationVerificationService
                .sendRegistrationOtp(request.getEmail());

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(Map.of(

                    "message",
                    otpSent
                        ? "Registration successful. Check your email."
                        : "Registration successful. OTP delivery pending.",

                    "email",
                    request.getEmail(),

                    "emailVerified",
                    false,

                    "verificationRequired",
                    true,

                    "otpSent",
                    otpSent
                ));
    }

    // Secure Login API

    @PostMapping("/login")
    public ResponseEntity<?> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {

        // Validate email and password

        authService.login(request);

        String email = request.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        // Check email verification status

        boolean emailVerified =
                authService.isEmailVerified(email);

        // Assign role based on verification status

        String role = emailVerified
                ? "ROLE_USER"
                : "ROLE_UNVERIFIED";

        var authentication =
            new UsernamePasswordAuthenticationToken(
                email,
                null,
                List.of(
                    new SimpleGrantedAuthority(role)
                )
            );

        // Create secure session

        httpRequest.getSession(true);

        httpRequest.changeSessionId();

        SecurityContext context =
            SecurityContextHolder.createEmptyContext();

        context.setAuthentication(authentication);

        SecurityContextHolder.setContext(context);

        new HttpSessionSecurityContextRepository()
            .saveContext(
                context,
                httpRequest,
                httpResponse
            );

        // Return verification status

        return ResponseEntity.ok(
            Map.of(

                "message",
                emailVerified
                    ? "Login successful"
                    : "Email verification required",

                "email",
                email,

                "emailVerified",
                emailVerified,

                "verificationRequired",
                !emailVerified
            )
        );
    }

    // Check logged-in user

    @GetMapping("/me")
    public Map<String, Object> me(Principal principal) {

        Map<String, Object> details =
            new HashMap<>(
                authService.getAccountDetails(
                    principal.getName()
                )
            );

        boolean emailVerified =
            authService.isEmailVerified(
                principal.getName()
            );

        details.put(
            "emailVerified",
            emailVerified
        );

        details.put(
            "verificationRequired",
            !emailVerified
        );

        return details;
    }
}


