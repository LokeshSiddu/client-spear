package com.clientsphere.backend.service;

import com.clientsphere.backend.entity.User;
import com.clientsphere.backend.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;

@Service
public class RegistrationVerificationService {

    private final UserRepository userRepository;

    private final EmailVerificationService
            verificationService;

    private final EmailService emailService;

    public RegistrationVerificationService(
            UserRepository userRepository,
            EmailVerificationService verificationService,
            EmailService emailService) {

        this.userRepository = userRepository;
        this.verificationService = verificationService;
        this.emailService = emailService;
    }

    public boolean sendRegistrationOtp(String email) {

        String normalizedEmail = email
                .trim()
                .toLowerCase(Locale.ROOT);

        User user = userRepository
                .findByEmail(normalizedEmail)
                .orElse(null);

        if (user == null || user.isEmailVerified()) {

            return false;
        }

        try {

            String otp = verificationService
                    .createOtp(user.getId());

            emailService.sendVerificationOtp(
                user.getEmail(),
                otp
            );

            return true;

        } catch (ResponseStatusException e) {

            return false;
        }
    }
}