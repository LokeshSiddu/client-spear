package com.clientsphere.backend.service;

import com.clientsphere.backend.dto.RegisterRequest;
import com.clientsphere.backend.dto.LoginRequest;
import com.clientsphere.backend.entity.User;
import com.clientsphere.backend.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.Map;
import java.util.Locale;
import java.nio.charset.StandardCharsets;

@Service
public class AuthService {

    private final UserRepository userRepository;

    private final PasswordEncoder passwordEncoder;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // =====================================
    // USER REGISTRATION
    // =====================================

    public String register(RegisterRequest request) {

        String email = request.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmail(email)) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Email is already registered"
            );
        }

        if (request.getPassword()
                .getBytes(StandardCharsets.UTF_8)
                .length > 72) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Password exceeds BCrypt limit"
            );
        }

        User user = new User();

        user.setFullName(
            request.getFullName().trim()
        );

        user.setEmail(email);

        user.setPassword(
            passwordEncoder.encode(
                request.getPassword()
            )
        );

        user.setRole("USER");
        user.setProvider("LOCAL");

        // New local accounts require verification

        user.setEmailVerified(false);
        user.setEmailVerifiedAt(null);

        try {

            userRepository.save(user);

        } catch (DataIntegrityViolationException e) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Unable to register this account"
            );
        }

        return "Registration successful";
    }

    // =====================================
    // VERIFY LOGIN CREDENTIALS
    // =====================================

    public String login(LoginRequest request) {

        String email = request.getEmail()
                .trim()
                .toLowerCase(Locale.ROOT);

        User user = userRepository.findByEmail(email)

            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid email or password"
                )
            );

        if (user.getPassword() == null

            || request.getPassword()
                .getBytes(StandardCharsets.UTF_8)
                .length > 72

            || !passwordEncoder.matches(
                request.getPassword(),
                user.getPassword()
            )) {

            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Invalid email or password"
            );
        }

        return "Credentials verified";
    }

    // =====================================
    // GET USER ACCOUNT DETAILS
    // =====================================

    public Map<String, Object> getAccountDetails(
            String email) {

        User user = findUserByEmail(email);

        return Map.of(

            "id", user.getId(),

            "fullName", user.getFullName(),

            "email", user.getEmail(),

            "provider", user.getProvider(),

            "googleLinked",
                user.getGoogleId() != null,

            "hasPassword",
                user.getPassword() != null,

            "emailVerified",
                user.isEmailVerified(),

            "verificationRequired",
                !user.isEmailVerified()
        );
    }

    // =====================================
    // CHECK ACTUAL EMAIL VERIFICATION
    // =====================================

    public boolean isEmailVerified(String email) {

        User user = findUserByEmail(email);

        return user.isEmailVerified();
    }

    // =====================================
    // FIND USER FROM DATABASE
    // =====================================

    private User findUserByEmail(String email) {

        String normalizedEmail = email
                .trim()
                .toLowerCase(Locale.ROOT);

        return userRepository

            .findByEmail(normalizedEmail)

            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "User not found"
                )
            );
    }
}