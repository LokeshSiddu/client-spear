package com.clientsphere.backend.service;

import com.clientsphere.backend.entity.Sale;
import com.clientsphere.backend.dto.SaleRequest;

import com.clientsphere.backend.repository.SaleRepository;
import com.clientsphere.backend.repository.CustomerRepository;
import com.clientsphere.backend.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.ArrayList;
import java.util.Locale;

@Service
@Transactional
public class SaleService {

    private final SaleRepository saleRepository;
    private final CustomerRepository customerRepository;
    private final UserRepository userRepository;

    public SaleService(
            SaleRepository saleRepository,
            CustomerRepository customerRepository,
            UserRepository userRepository) {

        this.saleRepository = saleRepository;
        this.customerRepository = customerRepository;
        this.userRepository = userRepository;
    }

    // Identify the logged-in business owner
    private Long getCurrentOwnerId() {

        Authentication authentication =
            SecurityContextHolder.getContext()
                .getAuthentication();

        if (authentication == null ||
            !authentication.isAuthenticated() ||
            authentication instanceof AnonymousAuthenticationToken) {

            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Login required"
            );
        }

        return userRepository
            .findByEmail(authentication.getName())
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "User not found"
                )
            ).getId();
    }

    // Verify that the customer belongs to the owner
    private void validateCustomer(
            Long customerId, Long ownerId) {

        customerRepository
            .findByIdAndOwnerId(customerId, ownerId)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Customer not found"
                )
            );
    }

    // Add a new sale
    public Sale addSale(SaleRequest request) {

        Long ownerId = getCurrentOwnerId();

        validateCustomer(
            request.getCustomerId(), ownerId
        );

        Sale sale = new Sale();

        sale.setOwnerId(ownerId);

        copySaleDetails(sale, request);

        return saleRepository.save(sale);
    }

    // Retrieve all sales
    public List<Sale> getAllSales() {

        return saleRepository
            .findByOwnerIdOrderBySaleDateDesc(
                getCurrentOwnerId()
            );
    }

    // Retrieve a particular sale
    public Sale getSaleById(Long id) {

        return saleRepository
            .findByIdAndOwnerId(
                id, getCurrentOwnerId()
            )
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Sale not found"
                )
            );
    }

    // Update a sale
    public Sale updateSale(
            Long id, SaleRequest request) {

        Sale sale = getSaleById(id);

        validateCustomer(
            request.getCustomerId(),
            getCurrentOwnerId()
        );

        copySaleDetails(sale, request);

        return saleRepository.save(sale);
    }

    // Delete a sale
    public void deleteSale(Long id) {

        Sale sale = getSaleById(id);

        saleRepository.delete(sale);
    }

    // Search sales
    public List<Sale> searchSales(String keyword) {

        String search = keyword == null
            ? ""
            : keyword.trim().toLowerCase(Locale.ROOT);

        return getAllSales().stream()
            .filter(sale ->
                contains(sale.getProductName(), search) ||
                contains(sale.getCategory(), search) ||
                contains(sale.getPaymentStatus(), search) ||
                contains(sale.getPaymentMethod(), search)
            )
            .toList();
    }

    private boolean contains(
            String value, String keyword) {

        return value != null &&
            value.toLowerCase(Locale.ROOT)
                .contains(keyword);
    }

    // Retrieve customer purchase history
    public List<Sale> getCustomerSales(Long customerId) {

        Long ownerId = getCurrentOwnerId();

        validateCustomer(customerId, ownerId);

        return saleRepository
            .findByOwnerIdAndCustomerIdOrderBySaleDateDesc(
                ownerId, customerId
            );
    }

    // Filter by payment status
    public List<Sale> getSalesByPaymentStatus(
            String status) {

        if (!List.of("Paid", "Partial", "Pending")
                .contains(status)) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid payment status"
            );
        }

        return saleRepository
            .findByOwnerIdAndPaymentStatus(
                getCurrentOwnerId(), status
            );
    }

    // Filter by category
    public List<Sale> getSalesByCategory(
            String category) {

        return saleRepository
            .findByOwnerIdAndCategoryIgnoreCase(
                getCurrentOwnerId(), category
            );
    }

    // Filter sales between two dates
    public List<Sale> getSalesBetweenDates(
            LocalDate startDate,
            LocalDate endDate) {

        if (startDate == null ||
            endDate == null ||
            startDate.isAfter(endDate)) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid date range"
            );
        }

        return saleRepository
            .findByOwnerIdAndSaleDateBetweenOrderBySaleDateDesc(
                getCurrentOwnerId(),
                startDate,
                endDate
            );
    }

    // Calculate overall sales statistics
    public Map<String, Object> getSaleStats() {

        Long ownerId = getCurrentOwnerId();

        LocalDate today = LocalDate.now();

        LocalDate monthStart =
            today.withDayOfMonth(1);

        LocalDate yearStart =
            today.withDayOfYear(1);

        Map<String, Object> stats = new HashMap<>();

        stats.put(
            "totalSales",
            saleRepository.countByOwnerId(ownerId)
        );

        stats.put(
            "totalRevenue",
            saleRepository.getTotalRevenue(ownerId)
        );

        stats.put(
            "totalPaidAmount",
            saleRepository.getTotalPaidAmount(ownerId)
        );

        stats.put(
            "totalPendingAmount",
            saleRepository.getTotalPendingAmount(ownerId)
        );

        stats.put(
            "paidSales",
            saleRepository.countByOwnerIdAndPaymentStatus(
                ownerId, "Paid"
            )
        );

        stats.put(
            "partialSales",
            saleRepository.countByOwnerIdAndPaymentStatus(
                ownerId, "Partial"
            )
        );

        stats.put(
            "pendingSales",
            saleRepository.countByOwnerIdAndPaymentStatus(
                ownerId, "Pending"
            )
        );

        stats.put(
            "monthlyRevenue",
            saleRepository.getRevenueBetweenDates(
                ownerId, monthStart, today
            )
        );

        stats.put(
            "yearlyRevenue",
            saleRepository.getRevenueBetweenDates(
                ownerId, yearStart, today
            )
        );

        return stats;
    }

    // Calculate customer lifetime purchase value
    public Map<String, Object> getCustomerStats(
            Long customerId) {

        Long ownerId = getCurrentOwnerId();

        validateCustomer(customerId, ownerId);

        Map<String, Object> stats = new HashMap<>();

        stats.put("customerId", customerId);

        stats.put(
            "totalPurchases",
            saleRepository.countByOwnerIdAndCustomerId(
                ownerId, customerId
            )
        );

        stats.put(
            "totalPurchaseValue",
            saleRepository.getCustomerPurchaseValue(
                ownerId, customerId
            )
        );

        return stats;
    }

    // Yearly sales analysis
    public List<Map<String, Object>> getYearlySales() {

        List<Object[]> rows =
            saleRepository.getYearlySales(
                getCurrentOwnerId()
            );

        List<Map<String, Object>> result =
            new ArrayList<>();

        for (Object[] row : rows) {

            Map<String, Object> item = new HashMap<>();

            item.put("year", row[0]);
            item.put("revenue", row[1]);

            result.add(item);
        }

        return result;
    }

    // Monthly sales analysis
    public List<Map<String, Object>> getMonthlySales(
            int year) {

        if (year < 1 || year > LocalDate.now().getYear()) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid year"
            );
        }

        List<Object[]> rows =
            saleRepository.getMonthlySales(
                getCurrentOwnerId(), year
            );

        Map<Integer, BigDecimal> monthlyData =
            new HashMap<>();

        for (Object[] row : rows) {

            int month = ((Number) row[0]).intValue();

            monthlyData.put(
                month, (BigDecimal) row[1]
            );
        }

        List<Map<String, Object>> result =
            new ArrayList<>();

        for (int month = 1; month <= 12; month++) {

            Map<String, Object> item = new HashMap<>();

            item.put("month", month);

            item.put(
                "revenue",
                monthlyData.getOrDefault(
                    month, BigDecimal.ZERO
                )
            );

            result.add(item);
        }

        return result;
    }

    // Category-wise sales analysis
    public List<Map<String, Object>> getCategoryWiseSales() {

        List<Object[]> rows =
            saleRepository.getCategoryWiseSales(
                getCurrentOwnerId()
            );

        List<Map<String, Object>> result =
            new ArrayList<>();

        for (Object[] row : rows) {

            Map<String, Object> item = new HashMap<>();

            item.put(
                "category",
                row[0] == null || row[0].toString().isBlank()
                    ? "Uncategorized"
                    : row[0]
            );

            item.put("revenue", row[1]);

            result.add(item);
        }

        return result;
    }

    // Retrieve top customers
    public List<Map<String, Object>> getTopCustomers() {

        Long ownerId = getCurrentOwnerId();

        List<Object[]> rows =
            saleRepository.getTopCustomers(ownerId);

        List<Map<String, Object>> result =
            new ArrayList<>();

        for (Object[] row : rows) {

            Long customerId =
                ((Number) row[0]).longValue();

            String customerName =
                customerRepository
                    .findByIdAndOwnerId(customerId, ownerId)
                    .map(customer -> customer.getFullName())
                    .orElse("Deleted Customer");

            Map<String, Object> item = new HashMap<>();

            item.put("customerId", customerId);
            item.put("customerName", customerName);
            item.put("purchaseValue", row[1]);

            result.add(item);
        }

        return result;
    }

    // Calculate and copy sale details
    private void copySaleDetails(
            Sale sale, SaleRequest request) {

        BigDecimal unitPrice = request.getUnitPrice();

        BigDecimal discount = request.getDiscount();

        BigDecimal paidAmount = request.getPaidAmount();

        BigDecimal subtotal = unitPrice.multiply(
            BigDecimal.valueOf(request.getQuantity())
        );

        // Discount cannot exceed subtotal
        if (discount.compareTo(subtotal) > 0) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Discount cannot exceed subtotal"
            );
        }

        BigDecimal totalAmount =
            subtotal.subtract(discount);

        BigDecimal maximumAmount =
            new BigDecimal("9999999999999.99");

        if (totalAmount.compareTo(maximumAmount) > 0) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Sale amount exceeds allowed limit"
            );
        }

        // Paid amount cannot exceed total
        if (paidAmount.compareTo(totalAmount) > 0) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Paid amount cannot exceed total amount"
            );
        }

        BigDecimal pendingAmount =
            totalAmount.subtract(paidAmount);

        String paymentStatus;

        if (pendingAmount.signum() == 0) {

            paymentStatus = "Paid";

        } else if (paidAmount.signum() == 0) {

            paymentStatus = "Pending";

        } else {

            paymentStatus = "Partial";
        }

        sale.setCustomerId(request.getCustomerId());
        sale.setProductName(request.getProductName().trim());
        sale.setCategory(request.getCategory());
        sale.setQuantity(request.getQuantity());
        sale.setUnitPrice(unitPrice);
        sale.setDiscount(discount);
        sale.setTotalAmount(totalAmount);
        sale.setPaidAmount(paidAmount);
        sale.setPendingAmount(pendingAmount);
        sale.setPaymentStatus(paymentStatus);
        sale.setPaymentMethod(request.getPaymentMethod());
        sale.setSaleDate(request.getSaleDate());
        sale.setNotes(request.getNotes());
    }
}