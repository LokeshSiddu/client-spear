package com.clientsphere.backend.service;

import com.clientsphere.backend.dto.ImportResponse;
import com.clientsphere.backend.entity.Customer;
import com.clientsphere.backend.entity.Sale;

import com.clientsphere.backend.repository.CustomerRepository;
import com.clientsphere.backend.repository.SaleRepository;
import com.clientsphere.backend.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.AnonymousAuthenticationToken;

import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

import java.util.List;
import java.util.Map;
import java.util.Locale;

@Service
public class SaleImportService {

    private final FileReadingService fileReadingService;

    private final SaleRepository saleRepository;

    private final CustomerRepository customerRepository;

    private final UserRepository userRepository;

    private final TransactionTemplate rowTransaction;

    private static final BigDecimal MAX_AMOUNT =
        new BigDecimal("9999999999999.99");

    public SaleImportService(
            FileReadingService fileReadingService,
            SaleRepository saleRepository,
            CustomerRepository customerRepository,
            UserRepository userRepository,
            PlatformTransactionManager transactionManager) {

        this.fileReadingService = fileReadingService;
        this.saleRepository = saleRepository;
        this.customerRepository = customerRepository;
        this.userRepository = userRepository;

        this.rowTransaction =
            new TransactionTemplate(transactionManager);

        this.rowTransaction.setPropagationBehavior(
            TransactionDefinition.PROPAGATION_REQUIRES_NEW
        );
    }

    // Import historical sales
    public ImportResponse importSales(MultipartFile file) {

        Long ownerId = getCurrentOwnerId();

        List<Map<String, String>> records =
            fileReadingService.readFile(file);

        ImportResponse response =
            new ImportResponse(
                file.getOriginalFilename(),
                "Sales"
            );

        for (Map<String, String> record : records) {

            int rowNumber = Integer.parseInt(
                record.get("_rowNumber")
            );

            try {

                String reference = requiredValue(
                    record,
                    "transactionreference",
                    "externalreference",
                    "transactionid"
                );

                validateLength(
                    reference, 100, "Transaction reference"
                );

                Boolean imported = rowTransaction.execute(
                    transaction -> {

                        if (saleRepository
                            .existsByOwnerIdAndExternalReference(
                                ownerId,
                                reference
                            )) {

                            return false;
                        }

                        Sale sale = createSale(
                            record,
                            ownerId,
                            reference
                        );

                        saleRepository.saveAndFlush(sale);

                        return true;
                    }
                );

                if (Boolean.TRUE.equals(imported)) {

                    response.addSuccess();

                } else {

                    response.addDuplicate(
                        rowNumber,
                        "Transaction reference already exists"
                    );
                }

            } catch (IllegalArgumentException ex) {

                response.addFailure(
                    rowNumber,
                    ex.getMessage()
                );

            } catch (Exception ex) {

                response.addFailure(
                    rowNumber,
                    "Unable to save sales record"
                );
            }
        }

        response.completeImport();

        return response;
    }

    // Convert spreadsheet row into Sale entity
    private Sale createSale(
            Map<String, String> record,
            Long ownerId,
            String reference) {

        Customer customer =
            findCustomer(record, ownerId);

        String productName = requiredValue(
            record,
            "productname",
            "product"
        );

        String category = getValue(
            record,
            "category",
            "productcategory"
        );

        int quantity = parseQuantity(
            requiredValue(
                record,
                "quantity",
                "qty"
            )
        );

        BigDecimal unitPrice = parseAmount(
            requiredValue(
                record,
                "unitprice",
                "price"
            ),
            "Unit price"
        );

        BigDecimal discount = parseAmount(
            getValue(record, "discount"),
            "Discount"
        );

        BigDecimal paidAmount = parseAmount(
            requiredValue(record, "paidamount"),
            "Paid amount"
        );

        LocalDate saleDate = parseDate(
            requiredValue(
                record,
                "saledate",
                "date",
                "transactiondate"
            )
        );

        String paymentMethod = getValue(
            record,
            "paymentmethod",
            "paymentmode"
        );

        String notes = getValue(
            record,
            "notes",
            "remarks"
        );

        validateLength(
            productName, 150, "Product name"
        );

        validateLength(
            category, 100, "Category"
        );

        validateLength(
            paymentMethod, 50, "Payment method"
        );

        validateLength(
            notes, 2000, "Notes"
        );

        // Calculate original sales amount
        BigDecimal grossAmount =
            unitPrice.multiply(
                BigDecimal.valueOf(quantity)
            );

        if (discount.compareTo(grossAmount) > 0) {

            throw new IllegalArgumentException(
                "Discount cannot exceed sales amount"
            );
        }

        // Calculate final sales amount
        BigDecimal totalAmount =
            grossAmount.subtract(discount);

        if (totalAmount.compareTo(MAX_AMOUNT) > 0) {

            throw new IllegalArgumentException(
                "Total amount exceeds allowed limit"
            );
        }

        if (paidAmount.compareTo(totalAmount) > 0) {

            throw new IllegalArgumentException(
                "Paid amount cannot exceed total amount"
            );
        }

        // Calculate pending payment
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

        Sale sale = new Sale();

        sale.setOwnerId(ownerId);

        sale.setCustomerId(customer.getId());

        sale.setExternalReference(reference);

        sale.setProductName(productName);

        sale.setCategory(category);

        sale.setQuantity(quantity);

        sale.setUnitPrice(unitPrice);

        sale.setDiscount(discount);

        sale.setTotalAmount(totalAmount);

        sale.setPaidAmount(paidAmount);

        sale.setPendingAmount(pendingAmount);

        sale.setPaymentStatus(paymentStatus);

        sale.setPaymentMethod(paymentMethod);

        sale.setSaleDate(saleDate);

        sale.setNotes(notes);

        return sale;
    }

    // Find customer belonging to the current owner
    private Customer findCustomer(
            Map<String, String> record,
            Long ownerId) {

        String customerId =
            getValue(record, "customerid");

        String email = getValue(
            record,
            "customeremail",
            "email"
        );

        if (!customerId.isBlank()) {

            Long id;

            try {

                id = Long.parseLong(customerId);

            } catch (NumberFormatException ex) {

                throw new IllegalArgumentException(
                    "Invalid customer ID"
                );
            }

            Customer customer = customerRepository
                .findByIdAndOwnerId(id, ownerId)
                .orElseThrow(() ->
                    new IllegalArgumentException(
                        "Customer ID not found in your account"
                    )
                );

            if (!email.isBlank() &&
                (customer.getEmail() == null ||
                 !email.equalsIgnoreCase(
                     customer.getEmail()
                 ))) {

                throw new IllegalArgumentException(
                    "Customer ID and email do not match"
                );
            }

            return customer;
        }

        if (!email.isBlank()) {

            List<Customer> customers =
                customerRepository
                    .findByOwnerIdAndEmailIgnoreCase(
                        ownerId,
                        email
                    );

            if (customers.isEmpty()) {

                throw new IllegalArgumentException(
                    "Customer email not found. Import customers first"
                );
            }

            if (customers.size() > 1) {

                throw new IllegalArgumentException(
                    "Multiple matching customers. Use customer ID"
                );
            }

            return customers.get(0);
        }

        throw new IllegalArgumentException(
            "Customer ID or customer email is required"
        );
    }

    // Validate quantity
    private int parseQuantity(String value) {

        try {

            int quantity = Integer.parseInt(value);

            if (quantity <= 0) {

                throw new IllegalArgumentException(
                    "Quantity must be greater than zero"
                );
            }

            return quantity;

        } catch (NumberFormatException ex) {

            throw new IllegalArgumentException(
                "Invalid quantity"
            );
        }
    }

    // Validate monetary amounts
    private BigDecimal parseAmount(
            String value,
            String fieldName) {

        if (value == null || value.isBlank()) {
            return BigDecimal.ZERO;
        }

        String cleaned = value.trim();

        // Accept plain numbers and standard comma grouping
        if (!cleaned.matches(
                "[0-9]+(\\.[0-9]{1,2})?"
            ) &&
            !cleaned.matches(
                "[0-9]{1,3}(,[0-9]{3})+(\\.[0-9]{1,2})?"
            )) {

            throw new IllegalArgumentException(
                fieldName + " must be a valid positive amount or zero"
            );
        }

        try {

            BigDecimal amount =
                new BigDecimal(
                    cleaned.replace(",", "")
                );

            if (amount.signum() < 0 ||
                amount.scale() > 2 ||
                amount.compareTo(MAX_AMOUNT) > 0) {

                throw new IllegalArgumentException(
                    "Invalid " + fieldName
                );
            }

            return amount;

        } catch (NumberFormatException ex) {

            throw new IllegalArgumentException(
                "Invalid " + fieldName
            );
        }
    }

    // Validate historical date
    private LocalDate parseDate(String value) {

        try {

            LocalDate date = LocalDate.parse(value);

            if (date.isAfter(LocalDate.now())) {

                throw new IllegalArgumentException(
                    "Sale date cannot be in the future"
                );
            }

            if (date.getYear() < 1000) {

                throw new IllegalArgumentException(
                    "Sale date is outside the supported range"
                );
            }

            return date;

        } catch (DateTimeParseException ex) {

            throw new IllegalArgumentException(
                "Sale date must use YYYY-MM-DD format"
            );
        }
    }

    // Read spreadsheet values
    private String getValue(
            Map<String, String> record,
            String... keys) {

        for (String key : keys) {

            String value = record.get(key);

            if (value != null && !value.isBlank()) {

                return value.trim();
            }
        }

        return "";
    }

    // Check required fields
    private String requiredValue(
            Map<String, String> record,
            String... keys) {

        String value = getValue(record, keys);

        if (value.isBlank()) {

            throw new IllegalArgumentException(
                keys[0] + " is required"
            );
        }

        return value;
    }

    // Check maximum text length
    private void validateLength(
            String value,
            int maxLength,
            String fieldName) {

        if (value.length() > maxLength) {

            throw new IllegalArgumentException(
                fieldName + " exceeds " +
                maxLength + " characters"
            );
        }
    }

    // Identify logged-in business owner
    private Long getCurrentOwnerId() {

        Authentication authentication =
            SecurityContextHolder.getContext()
                .getAuthentication();

        if (authentication == null ||
            !authentication.isAuthenticated() ||
            authentication instanceof
                AnonymousAuthenticationToken) {

            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Please log in first"
            );
        }

        return userRepository
            .findByEmail(authentication.getName())
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "User account not found"
                )
            )
            .getId();
    }
}