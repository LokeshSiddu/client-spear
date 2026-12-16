package com.clientsphere.backend.service;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import com.clientsphere.backend.dto.AiSaleRecord;
import com.clientsphere.backend.entity.Sale;
import com.clientsphere.backend.repository.SaleRepository;
import com.clientsphere.backend.repository.UserRepository;

@Service
public class AiIntegrationService {

    private final SaleRepository saleRepository;

    private final UserRepository userRepository;

    private final RestTemplate restTemplate;

    @Value("${ai.service.url}")
    private String aiServiceUrl;

    public AiIntegrationService(
            SaleRepository saleRepository,
            UserRepository userRepository,
            @Qualifier("aiRestTemplate")
            RestTemplate restTemplate) {

        this.saleRepository = saleRepository;

        this.userRepository = userRepository;

        this.restTemplate = restTemplate;
    }

    // Get authenticated user's ID

    private Long getCurrentOwnerId() {

        Authentication authentication =
                SecurityContextHolder
                .getContext()
                .getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof
                   AnonymousAuthenticationToken) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Please log in"
            );
        }

        String email = authentication.getName();

        return userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.UNAUTHORIZED,
                                "User not found"
                        )
                ).getId();
    }

    // Retrieve sales belonging to logged-in user

    private List<AiSaleRecord> getSalesData() {

        Long ownerId = getCurrentOwnerId();

        List<Sale> sales =
                saleRepository
                .findByOwnerIdOrderBySaleDateDesc(ownerId);

        if (sales.isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "No historical sales data available"
            );
        }

        return sales.stream()
                .map(sale -> new AiSaleRecord(

                        sale.getId(),

                        sale.getCustomerId(),

                        sale.getProductName(),

                        sale.getCategory() == null
                                ? "Uncategorized"
                                : sale.getCategory(),

                        sale.getQuantity(),

                        sale.getTotalAmount(),

                        sale.getSaleDate()

                )).toList();
    }

    // Send data to Python FastAPI

    private Object callPythonApi(
            String endpoint,
            Map<String, Object> requestBody) {

        try {

            Object response =
                    restTemplate.postForObject(
                            aiServiceUrl + endpoint,
                            requestBody,
                            Object.class
                    );

            if (response == null) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Empty response from AI service"
                );
            }

            return response;

        } catch (RestClientResponseException error) {

            if (error.getStatusCode().value() == 400
                    || error.getStatusCode().value() == 422) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "AI analysis could not be completed. "
                        + "Check historical sales data."
                );
            }

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "AI service returned an error"
            );

        } catch (RestClientException error) {

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Python AI service is unavailable"
            );
        }
    }

    // Validate forecast duration

    private void validateMonths(int months) {

        if (months < 1 || months > 12) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Forecast months must be between 1 and 12"
            );
        }
    }

    // AI service health

    public Object checkHealth() {

        getCurrentOwnerId();

        try {

            return restTemplate.getForObject(
                    aiServiceUrl + "/health",
                    Object.class
            );

        } catch (RestClientException error) {

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Python AI service is unavailable"
            );
        }
    }

    // Historical data preprocessing

    public Object preprocessData() {

        return callPythonApi(
                "/preprocess",
                Map.of("sales", getSalesData())
        );
    }

    // Sales forecasting

    public Object forecastSales(int months) {

        validateMonths(months);

        return callPythonApi(
                "/forecast/sales",
                Map.of(
                        "sales", getSalesData(),
                        "forecastMonths", months
                )
        );
    }

    // Customer churn risk

    public Object predictChurn() {

        return callPythonApi(
                "/predict/churn",
                Map.of("sales", getSalesData())
        );
    }

    // Product demand prediction

    public Object predictDemand(int months) {

        validateMonths(months);

        return callPythonApi(
                "/predict/demand",
                Map.of(
                        "sales", getSalesData(),
                        "forecastMonths", months
                )
        );
    }

    // Business recommendations

    public Object getRecommendations() {

        return callPythonApi(
                "/recommendations",
                Map.of("sales", getSalesData())
        );
    }
}