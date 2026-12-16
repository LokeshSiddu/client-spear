package com.clientsphere.backend.config;

import jakarta.servlet.http.HttpServletRequest;
import com.clientsphere.backend.service.GoogleLinkSessionService;

import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;

public class GoogleAuthorizationRequestResolver
        implements OAuth2AuthorizationRequestResolver {

    private final DefaultOAuth2AuthorizationRequestResolver delegate;

    private final GoogleLinkSessionService linkSessionService;

    public GoogleAuthorizationRequestResolver(
            ClientRegistrationRepository registrations,
            GoogleLinkSessionService linkSessionService) {

        this.delegate =
            new DefaultOAuth2AuthorizationRequestResolver(
                registrations,
                "/oauth2/authorization"
            );

        this.linkSessionService = linkSessionService;
    }

    @Override
    public OAuth2AuthorizationRequest resolve(
            HttpServletRequest request) {

        return customize(delegate.resolve(request), request);
    }

    @Override
    public OAuth2AuthorizationRequest resolve(
            HttpServletRequest request,
            String registrationId) {

        return customize(
            delegate.resolve(request, registrationId),
            request
        );
    }

    private OAuth2AuthorizationRequest customize(
            OAuth2AuthorizationRequest authorizationRequest,
            HttpServletRequest request) {

        if (authorizationRequest == null) {
            return null;
        }

        if ("true".equals(request.getParameter("link"))) {

            linkSessionService.bindState(
                request.getSession(false),
                authorizationRequest.getState()
            );

            return OAuth2AuthorizationRequest
                .from(authorizationRequest)
                .attributes(attributes ->
                    attributes.put("account_linking", true)
                )
                .additionalParameters(parameters ->
                    parameters.put("prompt", "select_account")
                )
                .build();
        }

        linkSessionService.clearLinkRequest(
            request.getSession(false)
        );

        return authorizationRequest;
    }
}