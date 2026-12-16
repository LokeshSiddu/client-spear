package com.clientsphere.backend.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.io.IOException;

public class GoogleOAuthCallbackContextFilter
        extends OncePerRequestFilter {

    @Override
    protected boolean shouldNotFilter(
            HttpServletRequest request) {

        return !request.getRequestURI().equals(
            request.getContextPath()
            + "/login/oauth2/code/google"
        );
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        RequestAttributes previous =
            RequestContextHolder.getRequestAttributes();

        ServletRequestAttributes attributes =
            new ServletRequestAttributes(
                request, response
            );

        RequestContextHolder.setRequestAttributes(
            attributes
        );

        try {

            filterChain.doFilter(request, response);

        } finally {

            try {
                attributes.requestCompleted();
            } finally {

                if (previous == null) {
                    RequestContextHolder
                        .resetRequestAttributes();
                } else {
                    RequestContextHolder
                        .setRequestAttributes(previous);
                }
            }
        }
    }
}