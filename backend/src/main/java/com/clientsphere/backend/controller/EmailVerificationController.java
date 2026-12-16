package com.clientsphere.backend.controller;

import com.clientsphere.backend.dto.VerifyOtpRequest;
import com.clientsphere.backend.dto.ResendOtpRequest;

import com.clientsphere.backend.entity.User;
import com.clientsphere.backend.repository.UserRepository;

import com.clientsphere.backend.service.EmailService;
import com.clientsphere.backend.service.EmailVerificationService;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class EmailVerificationController {

    private final UserRepository userRepository;

    private final EmailVerificationService verificationService;

    private final EmailService emailService;

    public EmailVerificationController(
            UserRepository userRepository,
            EmailVerificationService verificationService,
            EmailService emailService) {

        this.userRepository = userRepository;
        this.verificationService = verificationService;
        this.emailService = emailService;
    }

    // Identify the authenticated account

    private User getCurrentUser(
            Principal principal,
            String requestedEmail) {

        if (principal == null) {

            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Authentication required"
            );
        }

        String email = principal.getName()
                .trim()
                .toLowerCase(Locale.ROOT);

        String requested = requestedEmail
                .trim()
                .toLowerCase(Locale.ROOT);

        if (!email.equals(requested)) {

            throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Account mismatch"
            );
        }

        return userRepository.findByEmail(email)
                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Account not found"
                    )
                );
    }

    // Verify email OTP

    @PostMapping("/verify-email")
    public ResponseEntity<?> verifyEmail(
            @Valid @RequestBody VerifyOtpRequest request,
            Principal principal) {

        User user = getCurrentUser(
                principal,
                request.getEmail()
        );

        if (user.isEmailVerified()) {

            return ResponseEntity.ok(
                Map.of(
                    "message", "Email is already verified",
                    "emailVerified", true
                )
            );
        }

        boolean verified = verificationService.verifyOtp(
                user.getId(),
                request.getOtp()
        );

        if (!verified) {

            return ResponseEntity.badRequest().body(
                Map.of(
                    "message",
                    "Invalid, expired or blocked OTP",
                    "emailVerified", false
                )
            );
        }

        return ResponseEntity.ok(
            Map.of(
                "message",
                "Email verified successfully",
                "emailVerified", true
            )
        );
    }

    // Generate and resend OTP

    @PostMapping("/resend-otp")
    public ResponseEntity<?> resendOtp(
            @Valid @RequestBody ResendOtpRequest request,
            Principal principal) {

        User user = getCurrentUser(
                principal,
                request.getEmail()
        );

        if (user.isEmailVerified()) {

            return ResponseEntity.ok(
                Map.of(
                    "message", "Email is already verified",
                    "emailVerified", true
                )
            );
        }

        String otp = verificationService.createOtp(
                user.getId()
        );

        emailService.sendVerificationOtp(
                user.getEmail(),
                otp
        );

        return ResponseEntity.ok(
            Map.of(
                "message",
                "Verification OTP sent successfully",
                "expiresIn", 300,
                "resendAfter", 60
            )
        );
    }
}