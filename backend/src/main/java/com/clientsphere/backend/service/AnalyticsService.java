package com.clientsphere.backend.service;

import com.clientsphere.backend.dto.AnalyticsResponse;
import com.clientsphere.backend.dto.AnalyticsResponse.*;

import com.clientsphere.backend.entity.Customer;

import com.clientsphere.backend.repository.AnalyticsRepository;
import com.clientsphere.backend.repository.CustomerRepository;
import com.clientsphere.backend.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.AnonymousAuthenticationToken;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;

import java.time.LocalDate;
import java.time.Month;
import java.time.format.TextStyle;

import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class AnalyticsService {

    private final AnalyticsRepository analyticsRepository;
    private final CustomerRepository customerRepository;
    private final UserRepository userRepository;

    private static final BigDecimal ZERO =
        BigDecimal.ZERO.setScale(2);

    public AnalyticsService(
            AnalyticsRepository analyticsRepository,
            CustomerRepository customerRepository,
            UserRepository userRepository) {

        this.analyticsRepository = analyticsRepository;
        this.customerRepository = customerRepository;
        this.userRepository = userRepository;
    }

    // Get logged-in business owner

    private Long getCurrentOwnerId() {

        Authentication authentication =
            SecurityContextHolder.getContext()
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

        return userRepository
            .findByEmail(authentication.getName())
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "User not found"
                )
            )
            .getId();
    }

    // Main analytics method

    public AnalyticsResponse getAnalytics(int year) {

        int currentYear = LocalDate.now().getYear();

        if (year < 1900 || year > currentYear) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid analytics year"
            );
        }

        Long ownerId = getCurrentOwnerId();

        // Overall business performance

        BigDecimal totalRevenue = money(
            analyticsRepository.getTotalRevenue(ownerId)
        );

        BigDecimal receivedPayments = money(
            analyticsRepository.getReceivedPayments(ownerId)
        );

        BigDecimal pendingPayments = money(
            analyticsRepository.getPendingPayments(ownerId)
        );

        long totalTransactions =
            analyticsRepository.getTotalTransactions(ownerId);

        long purchasingCustomers =
            analyticsRepository.getPurchasingCustomers(ownerId);

        BigDecimal averageTransactionValue =
            divide(totalRevenue, totalTransactions);

        // Selected year comparison

        LocalDate startDate =
            LocalDate.of(year, 1, 1);

        LocalDate endDate =
            year == currentYear
                ? LocalDate.now()
                : LocalDate.of(year, 12, 31);

        LocalDate previousStart =
            startDate.minusYears(1);

        LocalDate previousEnd =
            endDate.minusYears(1);

        BigDecimal currentYearRevenue = money(
            analyticsRepository.getRevenueBetweenDates(
                ownerId,
                startDate,
                endDate
            )
        );

        BigDecimal previousYearRevenue = money(
            analyticsRepository.getRevenueBetweenDates(
                ownerId,
                previousStart,
                previousEnd
            )
        );

        BigDecimal revenueGrowth = growth(
            currentYearRevenue,
            previousYearRevenue
        );

        // Customer analytics

        List<Object[]> customerRows =
            analyticsRepository
                .getCustomerPurchaseAnalytics(ownerId);

        long repeatCustomers = customerRows.stream()
            .filter(row ->
                ((Number) row[1]).longValue() > 1
            )
            .count();

        BigDecimal repeatCustomerRate =
            percentage(
                BigDecimal.valueOf(repeatCustomers),
                BigDecimal.valueOf(purchasingCustomers)
            );

        List<CustomerPerformance> topCustomers =
            buildCustomerPerformance(
                ownerId,
                customerRows
            );

        // Return complete analytics response

        return new AnalyticsResponse(

            year,

            totalRevenue,
            receivedPayments,
            pendingPayments,

            totalTransactions,
            purchasingCustomers,

            averageTransactionValue,

            currentYearRevenue,
            previousYearRevenue,
            revenueGrowth,

            repeatCustomers,
            repeatCustomerRate,

            buildYearlyRevenue(ownerId),

            buildMonthlyRevenue(ownerId, year),

            buildCategoryRevenue(
                ownerId,
                totalRevenue
            ),

            buildProductPerformance(ownerId),

            topCustomers,

            buildPaymentDistribution(ownerId),

            buildSeasonalSales(ownerId),

            buildCustomerAcquisition(ownerId)
        );
    }

    // 1. Yearly revenue analysis

    private List<YearlyRevenue> buildYearlyRevenue(
            Long ownerId) {

        List<Object[]> rows =
            analyticsRepository.getYearlyRevenue(ownerId);

        Map<Integer, BigDecimal> revenueMap =
            new TreeMap<>();

        for (Object[] row : rows) {

            int year =
                ((Number) row[0]).intValue();

            revenueMap.put(
                year,
                money(row[1])
            );
        }

        List<YearlyRevenue> result =
            new ArrayList<>();

        if (revenueMap.isEmpty()) {
            return result;
        }

        int firstYear =
            Collections.min(revenueMap.keySet());

        int lastYear =
            Collections.max(revenueMap.keySet());

        BigDecimal previousRevenue = null;

        for (int year = firstYear;
                year <= lastYear;
                year++) {

            BigDecimal revenue =
                revenueMap.getOrDefault(year, ZERO);

            BigDecimal growthPercentage =
                previousRevenue == null
                    ? null
                    : growth(revenue, previousRevenue);

            result.add(
                new YearlyRevenue(
                    year,
                    revenue,
                    growthPercentage
                )
            );

            previousRevenue = revenue;
        }

        return result;
    }

    // 2. Monthly revenue analysis

    private List<MonthlyRevenue> buildMonthlyRevenue(
            Long ownerId,
            int year) {

        List<Object[]> rows =
            analyticsRepository.getMonthlyRevenue(
                ownerId,
                year
            );

        Map<Integer, BigDecimal> revenueMap =
            new HashMap<>();

        for (Object[] row : rows) {

            revenueMap.put(
                ((Number) row[0]).intValue(),
                money(row[1])
            );
        }

        List<MonthlyRevenue> result =
            new ArrayList<>();

        for (int month = 1; month <= 12; month++) {

            result.add(
                new MonthlyRevenue(
                    month,
                    monthName(month),
                    revenueMap.getOrDefault(
                        month,
                        ZERO
                    )
                )
            );
        }

        return result;
    }

    // 3. Category-wise revenue

    private List<CategoryRevenue> buildCategoryRevenue(
            Long ownerId,
            BigDecimal totalRevenue) {

        List<CategoryRevenue> result =
            new ArrayList<>();

        for (Object[] row :
                analyticsRepository
                    .getCategoryRevenue(ownerId)) {

            String category =
                String.valueOf(row[0]);

            BigDecimal revenue =
                money(row[1]);

            result.add(
                new CategoryRevenue(
                    category,
                    revenue,
                    percentage(
                        revenue,
                        totalRevenue
                    )
                )
            );
        }

        return result;
    }

    // 4. Best-selling products

    private List<ProductPerformance>
            buildProductPerformance(Long ownerId) {

        return analyticsRepository
            .getBestSellingProducts(ownerId)
            .stream()
            .limit(10)
            .map(row ->
                new ProductPerformance(
                    String.valueOf(row[0]),
                    ((Number) row[1]).longValue(),
                    money(row[2])
                )
            )
            .toList();
    }

    // 5. Customer purchasing behaviour

    private List<CustomerPerformance>
            buildCustomerPerformance(
                Long ownerId,
                List<Object[]> rows) {

        Map<Long, Customer> customerMap =
            customerRepository
                .findByOwnerIdOrderByCreatedAtDesc(ownerId)
                .stream()
                .collect(
                    Collectors.toMap(
                        Customer::getId,
                        customer -> customer
                    )
                );

        List<CustomerPerformance> result =
            new ArrayList<>();

        for (Object[] row : rows) {

            Long customerId =
                ((Number) row[0]).longValue();

            Customer customer =
                customerMap.get(customerId);

            String customerName =
                customer != null
                    ? customer.getFullName()
                    : "Deleted customer";

            String company =
                customer != null
                    ? customer.getCompany()
                    : "";

            long totalPurchases =
                ((Number) row[1]).longValue();

            BigDecimal totalPurchaseValue =
                money(row[2]);

            BigDecimal averagePurchaseValue =
                divide(
                    totalPurchaseValue,
                    totalPurchases
                );

            LocalDate lastPurchaseDate =
                (LocalDate) row[4];

            String segment =
                classifyCustomer(
                    totalPurchases,
                    totalPurchaseValue,
                    lastPurchaseDate
                );

            result.add(
                new CustomerPerformance(
                    customerId,
                    customerName,
                    company,
                    totalPurchases,
                    totalPurchaseValue,
                    averagePurchaseValue,
                    lastPurchaseDate,
                    segment
                )
            );
        }

        return result.stream()
            .limit(10)
            .toList();
    }

    // 6. Customer segmentation

    private String classifyCustomer(
            long purchases,
            BigDecimal purchaseValue,
            LocalDate lastPurchaseDate) {

        if (lastPurchaseDate != null
                && lastPurchaseDate.isBefore(
                    LocalDate.now().minusDays(180)
                )) {

            return "At Risk";
        }

        if (purchaseValue.compareTo(
                new BigDecimal("500000")
            ) >= 0) {

            return "VIP";
        }

        if (purchases >= 3) {

            return "Loyal";
        }

        if (purchases >= 2) {

            return "Repeat";
        }

        return "One-Time";
    }

    // 7. Payment distribution

    private List<PaymentDistribution>
            buildPaymentDistribution(Long ownerId) {

        return analyticsRepository
            .getPaymentDistribution(ownerId)
            .stream()
            .map(row ->
                new PaymentDistribution(
                    String.valueOf(row[0]),
                    ((Number) row[1]).longValue(),
                    money(row[2])
                )
            )
            .toList();
    }

    // 8. Seasonal sales analysis

    private List<SeasonalSales> buildSeasonalSales(
            Long ownerId) {

        Map<Integer, Object[]> monthMap =
            new HashMap<>();

        for (Object[] row :
                analyticsRepository
                    .getSeasonalSales(ownerId)) {

            monthMap.put(
                ((Number) row[0]).intValue(),
                row
            );
        }

        List<SeasonalSales> result =
            new ArrayList<>();

        for (int month = 1; month <= 12; month++) {

            Object[] row = monthMap.get(month);

            long transactions =
                row == null
                    ? 0
                    : ((Number) row[1]).longValue();

            BigDecimal revenue =
                row == null
                    ? ZERO
                    : money(row[2]);

            result.add(
                new SeasonalSales(
                    month,
                    monthName(month),
                    transactions,
                    revenue
                )
            );
        }

        return result;
    }

    // 9. Customer acquisition analysis

    private List<CustomerAcquisition>
            buildCustomerAcquisition(Long ownerId) {

        Map<Integer, Long> yearMap =
            new TreeMap<>();

        for (Object[] row :
                analyticsRepository
                    .getFirstPurchaseDates(ownerId)) {

            LocalDate firstPurchase =
                (LocalDate) row[1];

            if (firstPurchase != null) {

                yearMap.merge(
                    firstPurchase.getYear(),
                    1L,
                    Long::sum
                );
            }
        }

        List<CustomerAcquisition> result =
            new ArrayList<>();

        for (Map.Entry<Integer, Long> entry :
                yearMap.entrySet()) {

            result.add(
                new CustomerAcquisition(
                    entry.getKey(),
                    entry.getValue()
                )
            );
        }

        return result;
    }

    // Helper: Convert values into money

    private BigDecimal money(Object value) {

        if (value == null) {
            return ZERO;
        }

        return new BigDecimal(value.toString())
            .setScale(2, RoundingMode.HALF_UP);
    }

    // Helper: Average value

    private BigDecimal divide(
            BigDecimal amount,
            long count) {

        if (count == 0) {
            return ZERO;
        }

        return amount.divide(
            BigDecimal.valueOf(count),
            2,
            RoundingMode.HALF_UP
        );
    }

    // Helper: Percentage calculation

    private BigDecimal percentage(
            BigDecimal value,
            BigDecimal total) {

        if (total.signum() == 0) {
            return ZERO;
        }

        return value.multiply(
            BigDecimal.valueOf(100)
        ).divide(
            total,
            2,
            RoundingMode.HALF_UP
        );
    }

    // Helper: Revenue growth

    private BigDecimal growth(
            BigDecimal current,
            BigDecimal previous) {

        if (previous.signum() == 0) {
            return null;
        }

        return percentage(
            current.subtract(previous),
            previous
        );
    }

    // Helper: Month name

    private String monthName(int month) {

        return Month.of(month)
            .getDisplayName(
                TextStyle.SHORT,
                Locale.ENGLISH
            );
    }
}