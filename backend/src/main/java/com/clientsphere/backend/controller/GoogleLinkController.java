package com.clientsphere.backend.controller;

import com.clientsphere.backend.dto.GoogleLinkRequest;
import com.clientsphere.backend.service.GoogleLinkSessionService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth/google")
public class GoogleLinkController {

    private final GoogleLinkSessionService linkSessionService;

    public GoogleLinkController(
            GoogleLinkSessionService linkSessionService) {

        this.linkSessionService = linkSessionService;
    }

    @PostMapping("/link/start")
    public ResponseEntity<?> startLinking(
            @Valid @RequestBody GoogleLinkRequest request,
            HttpServletRequest httpRequest) {

        linkSessionService.createLinkRequest(
            request.getPassword(),
            httpRequest.getSession(true)
        );

        return ResponseEntity.ok(
            Map.of(
                "message", "Password verified",
                "expiresIn", 300,
                "authorizationUrl",
                "http://localhost:8080/oauth2/authorization/google?link=true"
            )
        );
    }

    @PostMapping("/link/cancel")
    public ResponseEntity<?> cancelLinking(
            HttpServletRequest request) {

        linkSessionService.clearLinkRequest(
            request.getSession(false)
        );

        return ResponseEntity.ok(
            Map.of(
                "message", "Linking request cancelled"
            )
        );
    }
}