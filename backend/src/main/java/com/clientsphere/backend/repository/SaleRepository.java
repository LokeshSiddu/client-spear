package com.clientsphere.backend.repository;

import com.clientsphere.backend.entity.Sale;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.time.LocalDate;
import java.math.BigDecimal;

public interface SaleRepository
        extends JpaRepository<Sale, Long> {

    // Get all sales belonging to the logged-in owner
    List<Sale> findByOwnerIdOrderBySaleDateDesc(
        Long ownerId
    );

    // Find a particular sale securely
    Optional<Sale> findByIdAndOwnerId(
        Long id, Long ownerId
    );

    // Get customer purchase history
    List<Sale> findByOwnerIdAndCustomerIdOrderBySaleDateDesc(
        Long ownerId, Long customerId
    );

    // Filter sales by payment status
    List<Sale> findByOwnerIdAndPaymentStatus(
        Long ownerId, String paymentStatus
    );

    // Filter sales by product category
    List<Sale> findByOwnerIdAndCategoryIgnoreCase(
        Long ownerId, String category
    );

    // Search by product name
    List<Sale> findByOwnerIdAndProductNameContainingIgnoreCase(
        Long ownerId, String productName
    );

    // Retrieve sales between two dates
    List<Sale> findByOwnerIdAndSaleDateBetweenOrderBySaleDateDesc(
        Long ownerId,
        LocalDate startDate,
        LocalDate endDate
    );

    // Count total sales
    long countByOwnerId(Long ownerId);

    // Count sales by payment status
    long countByOwnerIdAndPaymentStatus(
        Long ownerId, String paymentStatus
    );

    // Count customer purchases
    long countByOwnerIdAndCustomerId(
        Long ownerId, Long customerId
    );

    // Calculate total sales amount
    @Query("""
        SELECT COALESCE(SUM(s.totalAmount), 0)
        FROM Sale s
        WHERE s.ownerId = :ownerId
        """)
    BigDecimal getTotalRevenue(
        @Param("ownerId") Long ownerId
    );

    // Calculate total received payments
    @Query("""
        SELECT COALESCE(SUM(s.paidAmount), 0)
        FROM Sale s
        WHERE s.ownerId = :ownerId
        """)
    BigDecimal getTotalPaidAmount(
        @Param("ownerId") Long ownerId
    );

    // Calculate total pending payments
    @Query("""
        SELECT COALESCE(SUM(s.pendingAmount), 0)
        FROM Sale s
        WHERE s.ownerId = :ownerId
        """)
    BigDecimal getTotalPendingAmount(
        @Param("ownerId") Long ownerId
    );

    // Calculate revenue between two dates
    @Query("""
        SELECT COALESCE(SUM(s.totalAmount), 0)
        FROM Sale s
        WHERE s.ownerId = :ownerId
        AND s.saleDate BETWEEN :startDate AND :endDate
        """)
    BigDecimal getRevenueBetweenDates(
        @Param("ownerId") Long ownerId,
        @Param("startDate") LocalDate startDate,
        @Param("endDate") LocalDate endDate
    );

    // Calculate total customer purchase value
    @Query("""
        SELECT COALESCE(SUM(s.totalAmount), 0)
        FROM Sale s
        WHERE s.ownerId = :ownerId
        AND s.customerId = :customerId
        """)
    BigDecimal getCustomerPurchaseValue(
        @Param("ownerId") Long ownerId,
        @Param("customerId") Long customerId
    );

    // Calculate yearly sales
    @Query("""
        SELECT YEAR(s.saleDate), SUM(s.totalAmount)
        FROM Sale s
        WHERE s.ownerId = :ownerId
        GROUP BY YEAR(s.saleDate)
        ORDER BY YEAR(s.saleDate)
        """)
    List<Object[]> getYearlySales(
        @Param("ownerId") Long ownerId
    );

    // Calculate monthly sales for a particular year
    @Query("""
        SELECT MONTH(s.saleDate), SUM(s.totalAmount)
        FROM Sale s
        WHERE s.ownerId = :ownerId
        AND YEAR(s.saleDate) = :year
        GROUP BY MONTH(s.saleDate)
        ORDER BY MONTH(s.saleDate)
        """)
    List<Object[]> getMonthlySales(
        @Param("ownerId") Long ownerId,
        @Param("year") int year
    );

    // Calculate category-wise sales
    @Query("""
        SELECT s.category, SUM(s.totalAmount)
        FROM Sale s
        WHERE s.ownerId = :ownerId
        GROUP BY s.category
        ORDER BY SUM(s.totalAmount) DESC
        """)
    List<Object[]> getCategoryWiseSales(
        @Param("ownerId") Long ownerId
    );

    // Identify customers with highest purchase value
    @Query("""
        SELECT s.customerId, SUM(s.totalAmount)
        FROM Sale s
        WHERE s.ownerId = :ownerId
        GROUP BY s.customerId
        ORDER BY SUM(s.totalAmount) DESC
        """)
    List<Object[]> getTopCustomers(
        @Param("ownerId") Long ownerId
    );
    boolean existsByOwnerIdAndExternalReference(
    	    Long ownerId,
    	    String externalReference
    	);
}