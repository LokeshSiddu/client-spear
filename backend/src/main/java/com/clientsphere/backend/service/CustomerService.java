
package com.clientsphere.backend.service;

import com.clientsphere.backend.entity.Customer;
import com.clientsphere.backend.dto.CustomerRequest;
import com.clientsphere.backend.repository.CustomerRepository;
import com.clientsphere.backend.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Map;
import java.util.Locale;

@Service

@Transactional
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final UserRepository userRepository;

    public CustomerService(
            CustomerRepository customerRepository,
            UserRepository userRepository) {

        this.customerRepository = customerRepository;
        this.userRepository = userRepository;
    }

    // Identify the currently logged-in business owner

    private Long getCurrentOwnerId() {

        Authentication authentication =
            SecurityContextHolder.getContext()
                .getAuthentication();

        if (authentication == null ||
            !authentication.isAuthenticated() ||
            authentication instanceof AnonymousAuthenticationToken) {

            throw new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Please login first"
            );
        }

        String email = authentication.getName();

        return userRepository.findByEmail(email)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "User account not found"
                )
            ).getId();
    }

    // Add a new customer

    public Customer addCustomer(CustomerRequest request) {

        Customer customer = new Customer();

        customer.setOwnerId(getCurrentOwnerId());

        copyCustomerDetails(customer, request);

        return customerRepository.save(customer);
    }

    // Retrieve all customers of the logged-in account

    @Transactional(readOnly = true)
    public List<Customer> getAllCustomers() {

        return customerRepository
            .findByOwnerIdOrderByCreatedAtDesc(
                getCurrentOwnerId()
            );
    }

    // Retrieve a particular customer

    @Transactional(readOnly = true)
    public Customer getCustomerById(Long id) {

        return customerRepository
            .findByIdAndOwnerId(id, getCurrentOwnerId())
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Customer not found"
                )
            );
    }

    // Update an existing customer

    public Customer updateCustomer(
            Long id,
            CustomerRequest request) {

        Customer customer = getCustomerById(id);

        copyCustomerDetails(customer, request);

        return customerRepository.save(customer);
    }

    // Delete a customer

    public void deleteCustomer(Long id) {

        Customer customer = getCustomerById(id);

        customerRepository.delete(customer);
    }

    // Search customers

    @Transactional(readOnly = true)
    public List<Customer> searchCustomers(String keyword) {

        String search = keyword == null
            ? ""
            : keyword.trim().toLowerCase(Locale.ROOT);

        return getAllCustomers()
            .stream()
            .filter(customer ->
                contains(customer.getFullName(), search) ||
                contains(customer.getEmail(), search) ||
                contains(customer.getPhone(), search) ||
                contains(customer.getCompany(), search)
            )
            .toList();
    }

    private boolean contains(String value, String search) {

        return value != null &&
            value.toLowerCase(Locale.ROOT).contains(search);
    }

    // Filter customers by status

    @Transactional(readOnly = true)
    public List<Customer> getCustomersByStatus(String status) {

        return customerRepository.findByOwnerIdAndStatus(
            getCurrentOwnerId(),
            status
        );
    }

    // Customer statistics for the dashboard

    @Transactional(readOnly = true)
    public Map<String, Long> getCustomerStats() {

        Long ownerId = getCurrentOwnerId();

        return Map.of(

            "totalCustomers",
            customerRepository.countByOwnerId(ownerId),

            "activeCustomers",
            customerRepository.countByOwnerIdAndStatus(
                ownerId, "Active"
            ),

            "newCustomers",
            customerRepository.countByOwnerIdAndStatus(
                ownerId, "New"
            ),

            "inactiveCustomers",
            customerRepository.countByOwnerIdAndStatus(
                ownerId, "Inactive"
            )
        );
    }

    // Copy validated customer details

    private void copyCustomerDetails(
            Customer customer,
            CustomerRequest request) {

        customer.setFullName(request.getFullName().trim());
        customer.setEmail(request.getEmail());
        customer.setPhone(request.getPhone());
        customer.setCompany(request.getCompany());
        customer.setAddress(request.getAddress());
        customer.setStatus(request.getStatus());
        customer.setNotes(request.getNotes());
    }
}
