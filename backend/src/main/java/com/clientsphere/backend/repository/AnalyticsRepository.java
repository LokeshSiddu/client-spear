package com.clientsphere.backend.repository;

import com.clientsphere.backend.entity.Sale;

import org.springframework.data.repository.Repository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface AnalyticsRepository
        extends Repository<Sale, Long> {

    // 1. Total historical revenue

    @Query("""
        SELECT COALESCE(SUM(s.totalAmount), 0)
        FROM Sale s
        WHERE s.ownerId = :ownerId
        """)
    BigDecimal getTotalRevenue(
        @Param("ownerId") Long ownerId
    );


    // 2. Revenue between selected dates

    @Query("""
        SELECT COALESCE(SUM(s.totalAmount), 0)
        FROM Sale s
        WHERE s.ownerId = :ownerId
        AND s.saleDate BETWEEN :startDate
                           AND :endDate
        """)
    BigDecimal getRevenueBetweenDates(
        @Param("ownerId") Long ownerId,
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate
    );


    // 3. Year-wise revenue

    @Query("""
        SELECT YEAR(s.saleDate),
               SUM(s.totalAmount)
        FROM Sale s
        WHERE s.ownerId = :ownerId
        GROUP BY YEAR(s.saleDate)
        ORDER BY YEAR(s.saleDate)
        """)
    List<Object[]> getYearlyRevenue(
        @Param("ownerId") Long ownerId
    );


    // 4. Month-wise revenue

    @Query("""
        SELECT MONTH(s.saleDate),
               SUM(s.totalAmount)
        FROM Sale s
        WHERE s.ownerId = :ownerId
        AND YEAR(s.saleDate) = :year
        GROUP BY MONTH(s.saleDate)
        ORDER BY MONTH(s.saleDate)
        """)
    List<Object[]> getMonthlyRevenue(
        @Param("ownerId") Long ownerId,
        @Param("year") int year
    );


    // 5. Category-wise revenue

    @Query("""
        SELECT COALESCE(s.category, 'Uncategorized'),
               SUM(s.totalAmount)
        FROM Sale s
        WHERE s.ownerId = :ownerId
        GROUP BY COALESCE(
            s.category, 'Uncategorized'
        )
        ORDER BY SUM(s.totalAmount) DESC
        """)
    List<Object[]> getCategoryRevenue(
        @Param("ownerId") Long ownerId
    );


    // 6. Best-selling products

    @Query("""
        SELECT s.productName,
               SUM(s.quantity),
               SUM(s.totalAmount)
        FROM Sale s
        WHERE s.ownerId = :ownerId
        GROUP BY s.productName
        ORDER BY SUM(s.quantity) DESC
        """)
    List<Object[]> getBestSellingProducts(
        @Param("ownerId") Long ownerId
    );


    // 7. Customer purchasing behaviour

    @Query("""
        SELECT s.customerId,
               COUNT(s),
               SUM(s.totalAmount),
               AVG(s.totalAmount),
               MAX(s.saleDate)
        FROM Sale s
        WHERE s.ownerId = :ownerId
        GROUP BY s.customerId
        ORDER BY SUM(s.totalAmount) DESC
        """)
    List<Object[]> getCustomerPurchaseAnalytics(
        @Param("ownerId") Long ownerId
    );


    // 8. Total number of transactions

    @Query("""
        SELECT COUNT(s)
        FROM Sale s
        WHERE s.ownerId = :ownerId
        """)
    long getTotalTransactions(
        @Param("ownerId") Long ownerId
    );


    // 9. Number of purchasing customers

    @Query("""
        SELECT COUNT(DISTINCT s.customerId)
        FROM Sale s
        WHERE s.ownerId = :ownerId
        """)
    long getPurchasingCustomers(
        @Param("ownerId") Long ownerId
    );


    // 10. Total received payments

    @Query("""
        SELECT COALESCE(SUM(s.paidAmount), 0)
        FROM Sale s
        WHERE s.ownerId = :ownerId
        """)
    BigDecimal getReceivedPayments(
        @Param("ownerId") Long ownerId
    );


    // 11. Total pending payments

    @Query("""
        SELECT COALESCE(SUM(s.pendingAmount), 0)
        FROM Sale s
        WHERE s.ownerId = :ownerId
        """)
    BigDecimal getPendingPayments(
        @Param("ownerId") Long ownerId
    );


    // 12. Payment status distribution

    @Query("""
        SELECT s.paymentStatus,
               COUNT(s),
               SUM(s.totalAmount)
        FROM Sale s
        WHERE s.ownerId = :ownerId
        GROUP BY s.paymentStatus
        """)
    List<Object[]> getPaymentDistribution(
        @Param("ownerId") Long ownerId
    );


    // 13. Seasonal sales trends

    @Query("""
        SELECT MONTH(s.saleDate),
               COUNT(s),
               SUM(s.totalAmount)
        FROM Sale s
        WHERE s.ownerId = :ownerId
        GROUP BY MONTH(s.saleDate)
        ORDER BY MONTH(s.saleDate)
        """)
    List<Object[]> getSeasonalSales(
        @Param("ownerId") Long ownerId
    );


    // 14. First recorded purchase per customer

    @Query("""
        SELECT s.customerId,
               MIN(s.saleDate)
        FROM Sale s
        WHERE s.ownerId = :ownerId
        GROUP BY s.customerId
        """)
    List<Object[]> getFirstPurchaseDates(
        @Param("ownerId") Long ownerId
    );

}