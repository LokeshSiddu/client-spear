package com.clientsphere.backend.service;

import com.clientsphere.backend.entity.User;
import com.clientsphere.backend.repository.UserRepository;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;

import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;

import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;

import org.springframework.security.core.authority.SimpleGrantedAuthority;

import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

@Service
public class GoogleOAuth2UserService extends OidcUserService {

    private final UserRepository userRepository;

    private final GoogleLinkSessionService linkSessionService;

    private final GoogleAccountLinkingService linkingService;

    public GoogleOAuth2UserService(
            UserRepository userRepository,
            GoogleLinkSessionService linkSessionService,
            GoogleAccountLinkingService linkingService) {

        this.userRepository = userRepository;
        this.linkSessionService = linkSessionService;
        this.linkingService = linkingService;
    }

    @Override
    @Transactional
    public OidcUser loadUser(OidcUserRequest request)
            throws OAuth2AuthenticationException {

        // Validate authentication provider

        if (!"google".equals(
                request.getClientRegistration()
                       .getRegistrationId())) {

            throw failure("invalid_provider");
        }

        OidcUser googleUser = super.loadUser(request);

        String googleId = googleUser.getSubject();
        String email = googleUser.getEmail();
        String fullName = googleUser.getFullName();
        String picture = googleUser.getPicture();

        // Validate Google identity and verified email

        if (googleId == null
                || googleId.isBlank()
                || email == null
                || email.isBlank()
                || !Boolean.TRUE.equals(
                    googleUser.getEmailVerified())) {

            throw failure("unverified_email");
        }

        email = email.trim().toLowerCase(Locale.ROOT);

        // Obtain current HTTP request

        if (!(RequestContextHolder.getRequestAttributes()
                instanceof ServletRequestAttributes attributes)) {

            throw failure("invalid_request_context");
        }

        HttpServletRequest httpRequest =
                attributes.getRequest();

        User user;

        // =====================================
        // EXISTING ACCOUNT LINKING
        // =====================================

        if (Boolean.TRUE.equals(
                httpRequest.getAttribute(
                    "VERIFIED_GOOGLE_LINK_FLOW"))) {

            Long userId =
                linkSessionService.consumeLinkRequest(
                    httpRequest.getSession(false),
                    httpRequest.getParameter("state")
                );

            user = linkingService.linkAccount(
                userId,
                googleUser
            );

        } else {

            // =====================================
            // NORMAL GOOGLE LOGIN
            // =====================================

            user = userRepository
                    .findByGoogleId(googleId)
                    .orElse(null);

            if (user != null) {

                if (!user.getEmail().equals(email)) {

                    throw failure("email_changed");
                }

            } else {

                // Protect existing registered accounts

                if (userRepository.existsByEmail(email)) {

                    throw failure("account_link_required");
                }

                // Create new Google account

                user = new User();

                user.setFullName(
                    fullName == null || fullName.isBlank()
                        ? email
                        : fullName
                );

                user.setEmail(email);
                user.setGoogleId(googleId);
                user.setProvider("GOOGLE");
                user.setRole("USER");
                user.setPassword(null);
            }
        }

        // =====================================
        // COMMON GOOGLE EMAIL VERIFICATION
        // Applies to login and account linking
        // =====================================

        user.setProfilePicture(picture);

        if (!user.isEmailVerified()) {

            user.setEmailVerified(true);

            user.setEmailVerifiedAt(
                LocalDateTime.now()
            );
        }

        userRepository.saveAndFlush(user);

        // Return authenticated Google user

        return new DefaultOidcUser(

            List.of(
                new SimpleGrantedAuthority("ROLE_USER")
            ),

            googleUser.getIdToken(),

            googleUser.getUserInfo(),

            "email"
        );
    }

    private OAuth2AuthenticationException failure(
            String code) {

        return new OAuth2AuthenticationException(
            new OAuth2Error(code)
        );
    }
}