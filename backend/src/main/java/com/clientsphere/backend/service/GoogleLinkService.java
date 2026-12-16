package com.clientsphere.backend.service;

import com.clientsphere.backend.entity.User;
import com.clientsphere.backend.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;

@Service
public class GoogleLinkService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public GoogleLinkService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    private User getCurrentUser() {

        Authentication authentication =
            SecurityContextHolder.getContext()
                .getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof
                    AnonymousAuthenticationToken) {

            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Please login first"
            );
        }

        return userRepository
            .findByEmail(authentication.getName())
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "User not found"
                )
            );
    }

    public Long verifyPasswordForLinking(String password) {

        User user = getCurrentUser();

        if (user.getGoogleId() != null) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Google account is already linked"
            );
        }

        if (password == null
                || password.isBlank()
                || user.getPassword() == null
                || password.getBytes(
                    StandardCharsets.UTF_8).length > 72
                || !passwordEncoder.matches(
                    password, user.getPassword())) {

            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Invalid password"
            );
        }

        return user.getId();
    }
}
