package com.clientsphere.backend.service;

import com.clientsphere.backend.entity.User;

import com.clientsphere.backend.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;

import java.time.LocalDateTime;
import java.util.Locale;

@Service
public class GoogleAccountLinkingService {

    private final UserRepository userRepository;

    public GoogleAccountLinkingService(
            UserRepository userRepository) {

        this.userRepository = userRepository;
    }

    @Transactional
    public User linkAccount(
            Long userId,
            OidcUser googleUser) {

        String googleId = googleUser.getSubject();
        String email = googleUser.getEmail();

        if (googleId == null
                || googleId.isBlank()
                || email == null
                || email.isBlank()
                || !Boolean.TRUE.equals(
                    googleUser.getEmailVerified())) {

            throw failure("unverified_google_account");
        }

        email = email.trim()
                .toLowerCase(Locale.ROOT);

        User user = userRepository
            .findByIdForUpdate(userId)
            .orElseThrow(() ->
                failure("account_not_found")
            );

        if (!user.getEmail().equals(email)) {

            throw failure("email_mismatch");
        }

        if (user.getGoogleId() != null) {

            throw failure("account_already_linked");
        }

        if (userRepository.existsByGoogleId(googleId)) {

            throw failure("google_account_already_used");
        }

        user.setGoogleId(googleId);

        user.setProfilePicture(
            googleUser.getPicture()
        );

        user.setProvider("BOTH");
        
     // Verify email after successful Google linking

        if (!user.isEmailVerified()) {

            user.setEmailVerified(true);

            user.setEmailVerifiedAt(
                LocalDateTime.now()
            );
        }

        return userRepository.saveAndFlush(user);
    }

    private OAuth2AuthenticationException failure(
            String code) {

        return new OAuth2AuthenticationException(
            new OAuth2Error(code)
        );
    }
}