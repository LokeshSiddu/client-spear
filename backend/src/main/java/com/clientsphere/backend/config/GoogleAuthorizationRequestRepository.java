package com.clientsphere.backend.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.oauth2.client.web.AuthorizationRequestRepository;
import org.springframework.security.oauth2.client.web.HttpSessionOAuth2AuthorizationRequestRepository;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;

import java.util.Objects;

public class GoogleAuthorizationRequestRepository
        implements AuthorizationRequestRepository
            <OAuth2AuthorizationRequest> {

    private final HttpSessionOAuth2AuthorizationRequestRepository delegate =
        new HttpSessionOAuth2AuthorizationRequestRepository();

    @Override
    public OAuth2AuthorizationRequest loadAuthorizationRequest(
            HttpServletRequest request) {

        return delegate.loadAuthorizationRequest(request);
    }

    @Override
    public void saveAuthorizationRequest(
            OAuth2AuthorizationRequest authorizationRequest,
            HttpServletRequest request,
            HttpServletResponse response) {

        delegate.saveAuthorizationRequest(
            authorizationRequest,
            request,
            response
        );
    }

    @Override
    public OAuth2AuthorizationRequest removeAuthorizationRequest(
            HttpServletRequest request,
            HttpServletResponse response) {

        request.removeAttribute(
            "VERIFIED_GOOGLE_LINK_FLOW"
        );

        OAuth2AuthorizationRequest authorizationRequest =
            delegate.removeAuthorizationRequest(
                request,
                response
            );

        if (authorizationRequest != null
                && authorizationRequest.getState() != null
                && Objects.equals(
                    authorizationRequest.getState(),
                    request.getParameter("state"))
                && Boolean.TRUE.equals(
                    authorizationRequest.getAttribute(
                        "account_linking"))) {

            request.setAttribute(
                "VERIFIED_GOOGLE_LINK_FLOW",
                true
            );
        }

        return authorizationRequest;
    }
}