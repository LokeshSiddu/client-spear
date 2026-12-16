package com.clientsphere.backend.service;

import com.clientsphere.backend.dto.CustomerRequest;
import com.clientsphere.backend.dto.ImportResponse;
import com.clientsphere.backend.entity.Customer;
import com.clientsphere.backend.repository.CustomerRepository;
import com.clientsphere.backend.repository.UserRepository;

import jakarta.validation.Validator;
import jakarta.validation.ConstraintViolation;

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

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
public class CustomerImportService {

    private final FileReadingService fileReadingService;

    private final CustomerRepository customerRepository;

    private final UserRepository userRepository;

    private final Validator validator;

    private final TransactionTemplate rowTransaction;

    public CustomerImportService(
            FileReadingService fileReadingService,
            CustomerRepository customerRepository,
            UserRepository userRepository,
            Validator validator,
            PlatformTransactionManager transactionManager) {

        this.fileReadingService = fileReadingService;
        this.customerRepository = customerRepository;
        this.userRepository = userRepository;
        this.validator = validator;

        this.rowTransaction =
            new TransactionTemplate(transactionManager);

        this.rowTransaction.setPropagationBehavior(
            TransactionDefinition.PROPAGATION_REQUIRES_NEW
        );
    }

    // Import customer records
    public ImportResponse importCustomers(
            MultipartFile file) {

        Long ownerId = getCurrentOwnerId();

        List<Map<String, String>> records =
            fileReadingService.readFile(file);

        ImportResponse response =
            new ImportResponse(
                file.getOriginalFilename(),
                "Customers"
            );

        for (Map<String, String> record : records) {

            int rowNumber = Integer.parseInt(
                record.get("_rowNumber")
            );

            try {

                CustomerRequest request =
                    createCustomerRequest(record);

                String validationError =
                    validateCustomer(request);

                if (validationError != null) {

                    response.addFailure(
                        rowNumber,
                        validationError
                    );

                    continue;
                }

                String result = rowTransaction.execute(
                    transaction -> {

                        String duplicateReason =
                            checkDuplicate(ownerId, request);

                        if (duplicateReason != null) {
                            return duplicateReason;
                        }

                        Customer customer = new Customer();

                        customer.setOwnerId(ownerId);

                        customer.setFullName(
                            request.getFullName()
                        );

                        customer.setEmail(
                            request.getEmail()
                        );

                        customer.setPhone(
                            request.getPhone()
                        );

                        customer.setCompany(
                            request.getCompany()
                        );

                        customer.setAddress(
                            request.getAddress()
                        );

                        customer.setStatus(
                            request.getStatus()
                        );

                        customer.setNotes(
                            request.getNotes()
                        );

                        customerRepository.saveAndFlush(
                            customer
                        );

                        return null;
                    }
                );

                if (result == null) {

                    response.addSuccess();

                } else {

                    response.addDuplicate(
                        rowNumber,
                        result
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
                    "Unable to save customer record"
                );
            }
        }

        response.completeImport();

        return response;
    }

    // Convert Excel or CSV data into CustomerRequest
    private CustomerRequest createCustomerRequest(
            Map<String, String> record) {

        CustomerRequest request =
            new CustomerRequest();

        String fullName = getValue(
            record,
            "fullname",
            "customername",
            "clientname",
            "name"
        );

        String email = getValue(
            record,
            "email",
            "emailaddress"
        );

        String phone = getValue(
            record,
            "phone",
            "phonenumber",
            "mobile",
            "mobilenumber"
        );

        request.setFullName(fullName);

        request.setEmail(
            email.isBlank()
                ? null
                : email.toLowerCase(Locale.ROOT)
        );

        request.setPhone(
            phone.isBlank()
                ? null
                : phone.replaceAll("[\\s()-]", "")
        );

        request.setCompany(
            getValue(record, "company", "companyname")
        );

        request.setAddress(
            getValue(record, "address")
        );

        request.setNotes(
            getValue(record, "notes", "remarks")
        );

        request.setStatus(
            normalizeStatus(
                getValue(record, "status")
            )
        );

        return request;
    }

    // Validate customer information
    private String validateCustomer(
            CustomerRequest request) {

        Set<ConstraintViolation<CustomerRequest>>
            violations = validator.validate(request);

        if (!violations.isEmpty()) {

            return violations.stream()
                .map(violation ->
                    violation.getPropertyPath() +
                    ": " + violation.getMessage()
                )
                .sorted()
                .collect(Collectors.joining("; "));
        }

        boolean missingEmail =
            request.getEmail() == null ||
            request.getEmail().isBlank();

        boolean missingPhone =
            request.getPhone() == null ||
            request.getPhone().isBlank();

        if (missingEmail && missingPhone) {

            return "Email or phone number is required";
        }

        if (!missingPhone &&
            !request.getPhone().matches("\\+?[0-9]{7,15}")) {

            return "Invalid phone number";
        }

        return null;
    }

    // Check duplicate customers
    private String checkDuplicate(
            Long ownerId,
            CustomerRequest request) {

        String email = request.getEmail();

        String phone = request.getPhone();

        if (email != null && !email.isBlank()) {

            boolean emailExists =
                customerRepository
                    .existsByOwnerIdAndEmailIgnoreCase(
                        ownerId,
                        email
                    );

            if (emailExists) {

                return "Customer email already exists";
            }
        }

        if (phone != null && !phone.isBlank()) {

            boolean phoneExists =
                customerRepository
                    .existsByOwnerIdAndPhone(
                        ownerId,
                        phone
                    );

            if (phoneExists) {

                return "Customer phone already exists";
            }
        }

        return null;
    }

    // Read values using alternative column names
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

    // Standardize customer status
    private String normalizeStatus(String status) {

        if (status == null || status.isBlank()) {

            return "New";
        }

        return switch (
            status.trim().toLowerCase(Locale.ROOT)
        ) {

            case "new" -> "New";

            case "active" -> "Active";

            case "inactive" -> "Inactive";

            default -> throw new IllegalArgumentException(
                "Status must be New, Active or Inactive"
            );
        };
    }

    // Identify the logged-in business owner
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

        String email = authentication.getName();

        return userRepository.findByEmail(email)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "User account not found"
                )
            )
            .getId();
    }
}