package com.clientsphere.backend.controller;

import com.clientsphere.backend.dto.AnalyticsResponse;
import com.clientsphere.backend.service.AnalyticsService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(
            AnalyticsService analyticsService) {

        this.analyticsService = analyticsService;
    }

    // Get complete business analytics

    @GetMapping
    public ResponseEntity<AnalyticsResponse> getAnalytics(
            @RequestParam(required = false)
            Integer year) {

        int selectedYear = year != null
            ? year
            : LocalDate.now().getYear();

        AnalyticsResponse response =
            analyticsService.getAnalytics(
                selectedYear
            );

        return ResponseEntity.ok(response);
    }

}