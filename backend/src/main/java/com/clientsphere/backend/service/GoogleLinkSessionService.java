package com.clientsphere.backend.service;

import jakarta.servlet.http.HttpSession;

import com.clientsphere.backend.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.AnonymousAuthenticationToken;

import java.io.Serializable;
import java.time.Instant;
import java.time.Duration;
import java.util.Objects;

@Service
public class GoogleLinkSessionService {

    private static final String LINK_REQUEST =
        "GOOGLE_ACCOUNT_LINK_REQUEST";

    private static final Duration EXPIRATION =
        Duration.ofMinutes(5);

    private final GoogleLinkService googleLinkService;
    private final UserRepository userRepository;

    public GoogleLinkSessionService(
            GoogleLinkService googleLinkService,
            UserRepository userRepository) {

        this.googleLinkService = googleLinkService;
        this.userRepository = userRepository;
    }

    private record LinkRequest(
        Long userId,
        Instant expiresAt,
        String state
    ) implements Serializable {}

    public void createLinkRequest(
            String password,
            HttpSession session) {

        synchronized (session) {

            session.removeAttribute(LINK_REQUEST);

            Long userId = googleLinkService
                .verifyPasswordForLinking(password);

            session.setAttribute(
                LINK_REQUEST,
                new LinkRequest(
                    userId,
                    Instant.now().plus(EXPIRATION),
                    null
                )
            );
        }
    }

    public void bindState(
            HttpSession session,
            String state) {

        if (session == null
                || state == null
                || state.isBlank()) {

            throw failure("invalid_link_request");
        }

        synchronized (session) {

            Object value =
                session.getAttribute(LINK_REQUEST);

            if (!(value instanceof LinkRequest request)
                    || request.state() != null
                    || !Instant.now().isBefore(
                        request.expiresAt())) {

                throw failure("invalid_link_request");
            }

            verifyCurrentUser(request.userId());

            session.setAttribute(
                LINK_REQUEST,
                new LinkRequest(
                    request.userId(),
                    request.expiresAt(),
                    state
                )
            );
        }
    }

    public Long consumeLinkRequest(
            HttpSession session,
            String state) {

        if (session == null || state == null) {
            throw failure("invalid_link_session");
        }

        synchronized (session) {

            Object value =
                session.getAttribute(LINK_REQUEST);

            if (!(value instanceof LinkRequest request)) {
                throw failure("link_request_missing");
            }

            if (!Objects.equals(
                    request.state(), state)) {

                throw failure("invalid_oauth_state");
            }

            session.removeAttribute(LINK_REQUEST);

            if (!Instant.now().isBefore(
                    request.expiresAt())) {

                throw failure("link_request_expired");
            }

            verifyCurrentUser(request.userId());

            return request.userId();
        }
    }

    private void verifyCurrentUser(Long userId) {

        var authentication =
            SecurityContextHolder.getContext()
                .getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof
                    AnonymousAuthenticationToken) {

            throw failure("login_required");
        }

        var user = userRepository
            .findByEmail(authentication.getName())
            .orElseThrow(() ->
                failure("account_not_found")
            );

        if (!Objects.equals(user.getId(), userId)) {

            throw failure("account_mismatch");
        }
    }

    public void clearLinkRequest(
            HttpSession session) {

        if (session != null) {

            synchronized (session) {
                session.removeAttribute(LINK_REQUEST);
            }
        }
    }

    private OAuth2AuthenticationException failure(
            String code) {

        return new OAuth2AuthenticationException(
            new OAuth2Error(code)
        );
    }
}