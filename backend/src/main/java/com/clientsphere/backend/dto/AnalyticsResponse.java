package com.clientsphere.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record AnalyticsResponse(

    // Selected year
    int selectedYear,

    // Overall business performance
    BigDecimal totalRevenue,
    BigDecimal receivedPayments,
    BigDecimal pendingPayments,

    long totalTransactions,
    long purchasingCustomers,

    BigDecimal averageTransactionValue,

    // Yearly comparison
    BigDecimal currentYearRevenue,
    BigDecimal previousYearRevenue,
    BigDecimal revenueGrowth,

    // Customer performance
    long repeatCustomers,
    BigDecimal repeatCustomerRate,

    // Historical charts
    List<YearlyRevenue> yearlyRevenue,
    List<MonthlyRevenue> monthlyRevenue,
    List<CategoryRevenue> categoryRevenue,

    // Product analytics
    List<ProductPerformance> bestSellingProducts,

    // Customer analytics
    List<CustomerPerformance> topCustomers,

    // Payment analytics
    List<PaymentDistribution> paymentDistribution,

    // Seasonal analytics
    List<SeasonalSales> seasonalSales,

    // Customer acquisition
    List<CustomerAcquisition> customerAcquisition

) {

    // 1. Yearly revenue

    public record YearlyRevenue(
        int year,
        BigDecimal revenue,
        BigDecimal growthPercentage
    ) {}


    // 2. Monthly revenue

    public record MonthlyRevenue(
        int month,
        String monthName,
        BigDecimal revenue
    ) {}


    // 3. Category revenue

    public record CategoryRevenue(
        String category,
        BigDecimal revenue,
        BigDecimal percentage
    ) {}


    // 4. Best-selling products

    public record ProductPerformance(
        String productName,
        long quantitySold,
        BigDecimal revenue
    ) {}


    // 5. Customer purchasing behaviour

    public record CustomerPerformance(
        Long customerId,
        String customerName,
        String company,
        long totalPurchases,
        BigDecimal totalPurchaseValue,
        BigDecimal averagePurchaseValue,
        LocalDate lastPurchaseDate,
        String segment
    ) {}


    // 6. Payment distribution

    public record PaymentDistribution(
        String paymentStatus,
        long transactionCount,
        BigDecimal totalAmount
    ) {}


    // 7. Seasonal sales

    public record SeasonalSales(
        int month,
        String monthName,
        long totalTransactions,
        BigDecimal revenue
    ) {}


    // 8. Customer acquisition

    public record CustomerAcquisition(
        int year,
        long newPurchasingCustomers
    ) {}

}