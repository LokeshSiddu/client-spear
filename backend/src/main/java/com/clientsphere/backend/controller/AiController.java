package com.clientsphere.backend.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.clientsphere.backend.service.AiIntegrationService;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final AiIntegrationService aiService;

    public AiController(
            AiIntegrationService aiService) {

        this.aiService = aiService;
    }

    // Python service health

    @GetMapping("/health")
    public ResponseEntity<Object> health() {

        return ResponseEntity.ok(
                aiService.checkHealth()
        );
    }

    // Historical data preprocessing

    @GetMapping("/preprocess")
    public ResponseEntity<Object> preprocess() {

        return ResponseEntity.ok(
                aiService.preprocessData()
        );
    }

    // Sales forecasting

    @GetMapping("/forecast")
    public ResponseEntity<Object> forecast(
            @RequestParam(defaultValue = "3")
            int months) {

        return ResponseEntity.ok(
                aiService.forecastSales(months)
        );
    }

    // Customer churn risk

    @GetMapping("/churn")
    public ResponseEntity<Object> churn() {

        return ResponseEntity.ok(
                aiService.predictChurn()
        );
    }

    // Product demand prediction

    @GetMapping("/demand")
    public ResponseEntity<Object> demand(
            @RequestParam(defaultValue = "3")
            int months) {

        return ResponseEntity.ok(
                aiService.predictDemand(months)
        );
    }

    // Business recommendations

    @GetMapping("/recommendations")
    public ResponseEntity<Object> recommendations() {

        return ResponseEntity.ok(
                aiService.getRecommendations()
        );
    }
}