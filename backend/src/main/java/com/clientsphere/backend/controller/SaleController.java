package com.clientsphere.backend.controller;

import com.clientsphere.backend.entity.Sale;
import com.clientsphere.backend.dto.SaleRequest;
import com.clientsphere.backend.service.SaleService;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.format.annotation.DateTimeFormat;

import java.util.List;
import java.util.Map;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/sales")
public class SaleController {

    private final SaleService saleService;

    public SaleController(SaleService saleService) {
        this.saleService = saleService;
    }

    // Add a new sale
    @PostMapping
    public ResponseEntity<Sale> addSale(
            @Valid @RequestBody SaleRequest request) {

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(saleService.addSale(request));
    }

    // Get all sales
    @GetMapping
    public List<Sale> getAllSales() {

        return saleService.getAllSales();
    }

    // Get a particular sale
    @GetMapping("/{id}")
    public Sale getSaleById(
            @PathVariable Long id) {

        return saleService.getSaleById(id);
    }

    // Update sale information
    @PutMapping("/{id}")
    public Sale updateSale(
            @PathVariable Long id,
            @Valid @RequestBody SaleRequest request) {

        return saleService.updateSale(id, request);
    }

    // Delete a sale
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteSale(
            @PathVariable Long id) {

        saleService.deleteSale(id);

        return ResponseEntity.noContent().build();
    }

    // Search sales
    @GetMapping("/search")
    public List<Sale> searchSales(
            @RequestParam(defaultValue = "")
            String keyword) {

        return saleService.searchSales(keyword);
    }

    // Get customer purchase history
    @GetMapping("/customer/{customerId}")
    public List<Sale> getCustomerSales(
            @PathVariable Long customerId) {

        return saleService.getCustomerSales(customerId);
    }

    // Filter by payment status
    @GetMapping("/payment-status")
    public List<Sale> getSalesByPaymentStatus(
            @RequestParam String status) {

        return saleService.getSalesByPaymentStatus(status);
    }

    // Filter by product category
    @GetMapping("/category")
    public List<Sale> getSalesByCategory(
            @RequestParam String category) {

        return saleService.getSalesByCategory(category);
    }

    // Filter sales between two dates
    @GetMapping("/date-range")
    public List<Sale> getSalesBetweenDates(

            @RequestParam
            @DateTimeFormat(
                iso = DateTimeFormat.ISO.DATE
            )
            LocalDate startDate,

            @RequestParam
            @DateTimeFormat(
                iso = DateTimeFormat.ISO.DATE
            )
            LocalDate endDate) {

        return saleService.getSalesBetweenDates(
            startDate, endDate
        );
    }

    // Get overall sales statistics
    @GetMapping("/stats")
    public Map<String, Object> getSaleStats() {

        return saleService.getSaleStats();
    }

    // Get individual customer statistics
    @GetMapping("/customer/{customerId}/stats")
    public Map<String, Object> getCustomerStats(
            @PathVariable Long customerId) {

        return saleService.getCustomerStats(customerId);
    }

    // Get yearly sales analytics
    @GetMapping("/analytics/yearly")
    public List<Map<String, Object>> getYearlySales() {

        return saleService.getYearlySales();
    }

    // Get monthly sales analytics
    @GetMapping("/analytics/monthly")
    public List<Map<String, Object>> getMonthlySales(
            @RequestParam int year) {

        return saleService.getMonthlySales(year);
    }

    // Get category-wise sales analytics
    @GetMapping("/analytics/categories")
    public List<Map<String, Object>> getCategoryWiseSales() {

        return saleService.getCategoryWiseSales();
    }

    // Get top customers
    @GetMapping("/analytics/top-customers")
    public List<Map<String, Object>> getTopCustomers() {

        return saleService.getTopCustomers();
    }
}