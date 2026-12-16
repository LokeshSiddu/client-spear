
package com.clientsphere.backend.controller;

import com.clientsphere.backend.dto.CustomerRequest;
import com.clientsphere.backend.entity.Customer;
import com.clientsphere.backend.service.CustomerService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/customers")
public class CustomerController {

    private final CustomerService customerService;

    public CustomerController(CustomerService customerService) {
        this.customerService = customerService;
    }

    // Add a new customer

    @PostMapping
    public ResponseEntity<Customer> addCustomer(
            @Valid @RequestBody CustomerRequest request) {

        Customer customer =
            customerService.addCustomer(request);

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(customer);
    }

    // Retrieve all customers

    @GetMapping
    public List<Customer> getAllCustomers() {

        return customerService.getAllCustomers();
    }

    // Retrieve a particular customer

    @GetMapping("/{id}")
    public Customer getCustomerById(
            @PathVariable Long id) {

        return customerService.getCustomerById(id);
    }

    // Update customer details

    @PutMapping("/{id}")
    public Customer updateCustomer(
            @PathVariable Long id,
            @Valid @RequestBody CustomerRequest request) {

        return customerService.updateCustomer(id, request);
    }

    // Delete a customer

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCustomer(
            @PathVariable Long id) {

        customerService.deleteCustomer(id);

        return ResponseEntity.noContent().build();
    }

    // Search customers

    @GetMapping("/search")
    public List<Customer> searchCustomers(
            @RequestParam(defaultValue = "") String keyword) {

        return customerService.searchCustomers(keyword);
    }

    // Filter customers by status

    @GetMapping("/status")
    public List<Customer> getCustomersByStatus(
            @RequestParam String status) {

        return customerService.getCustomersByStatus(status);
    }

    // Retrieve customer statistics

    @GetMapping("/stats")
    public Map<String, Long> getCustomerStats() {

        return customerService.getCustomerStats();
    }
}
