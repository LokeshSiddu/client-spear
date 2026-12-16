package com.clientsphere.backend.service;

import com.clientsphere.backend.entity.Lead;
import com.clientsphere.backend.entity.Customer;
import com.clientsphere.backend.dto.LeadRequest;

import com.clientsphere.backend.repository.LeadRepository;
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
import java.util.HashMap;
import java.util.Locale;
import java.math.BigDecimal;

@Service
@Transactional
public class LeadService {

    private final LeadRepository leadRepository;
    private final CustomerRepository customerRepository;
    private final UserRepository userRepository;

    public LeadService(
            LeadRepository leadRepository,
            CustomerRepository customerRepository,
            UserRepository userRepository) {

        this.leadRepository = leadRepository;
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

        String email = authentication.getName();

        return userRepository.findByEmail(email)
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "User not found"
                )
            ).getId();
    }

    // Add a new lead
    public Lead addLead(LeadRequest request) {

        if ("Converted".equals(request.getStatus())) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Use the lead conversion operation"
            );
        }

        Lead lead = new Lead();

        lead.setOwnerId(getCurrentOwnerId());

        copyLeadDetails(lead, request);

        return leadRepository.save(lead);
    }

    // Retrieve all leads
    public List<Lead> getAllLeads() {

        return leadRepository
            .findByOwnerIdOrderByCreatedAtDesc(
                getCurrentOwnerId()
            );
    }

    // Retrieve a particular lead
    public Lead getLeadById(Long id) {

        return leadRepository
            .findByIdAndOwnerId(
                id, getCurrentOwnerId()
            )
            .orElseThrow(() ->
                new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Lead not found"
                )
            );
    }

    // Update a lead
    public Lead updateLead(
            Long id, LeadRequest request) {

        Lead lead = getLeadById(id);

        if ("Converted".equals(lead.getStatus()) ||
            "Converted".equals(request.getStatus())) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Converted leads cannot be edited here"
            );
        }

        copyLeadDetails(lead, request);

        return leadRepository.save(lead);
    }

    // Delete a lead
    public void deleteLead(Long id) {

        Lead lead = getLeadById(id);

        leadRepository.delete(lead);
    }

    // Search leads
    public List<Lead> searchLeads(String keyword) {

        String search = keyword == null
            ? ""
            : keyword.trim().toLowerCase(Locale.ROOT);

        return getAllLeads().stream()
            .filter(lead ->
                contains(lead.getFullName(), search) ||
                contains(lead.getEmail(), search) ||
                contains(lead.getPhone(), search) ||
                contains(lead.getCompany(), search) ||
                contains(lead.getSource(), search)
            )
            .toList();
    }

    private boolean contains(
            String value, String keyword) {

        return value != null &&
            value.toLowerCase(Locale.ROOT)
                .contains(keyword);
    }

    // Filter by status
    public List<Lead> getLeadsByStatus(String status) {

        return leadRepository.findByOwnerIdAndStatus(
            getCurrentOwnerId(), status
        );
    }

    // Filter by priority
    public List<Lead> getLeadsByPriority(String priority) {

        return leadRepository.findByOwnerIdAndPriority(
            getCurrentOwnerId(), priority
        );
    }

    // Calculate lead statistics
    public Map<String, Object> getLeadStats() {

        Long ownerId = getCurrentOwnerId();

        long total =
            leadRepository.countByOwnerId(ownerId);

        long newLeads =
            leadRepository.countByOwnerIdAndStatus(
                ownerId, "New"
            );

        long qualified =
            leadRepository.countByOwnerIdAndStatus(
                ownerId, "Qualified"
            );

        long converted =
            leadRepository.countByOwnerIdAndStatus(
                ownerId, "Converted"
            );

        long lost =
            leadRepository.countByOwnerIdAndStatus(
                ownerId, "Lost"
            );

        long highPriority =
            leadRepository.countByOwnerIdAndPriority(
                ownerId, "High"
            );

        double conversionRate = total == 0
            ? 0.0
            : Math.round(
                (converted * 10000.0) / total
              ) / 100.0;

        BigDecimal expectedRevenue = getAllLeads()
            .stream()
            .filter(lead ->
                !"Lost".equals(lead.getStatus()) &&
                !"Converted".equals(lead.getStatus())
            )
            .map(Lead::getExpectedValue)
            .filter(value -> value != null)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, Object> stats = new HashMap<>();

        stats.put("totalLeads", total);
        stats.put("newLeads", newLeads);
        stats.put("qualifiedLeads", qualified);
        stats.put("convertedLeads", converted);
        stats.put("lostLeads", lost);
        stats.put("highPriorityLeads", highPriority);
        stats.put("conversionRate", conversionRate);
        stats.put("expectedRevenue", expectedRevenue);

        return stats;
    }

    // Convert a lead into a customer
    public Customer convertLead(Long id) {

        Lead lead = getLeadById(id);

        if ("Converted".equals(lead.getStatus())) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Lead is already converted"
            );
        }

        if ("Lost".equals(lead.getStatus())) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Reopen the lost lead before conversion"
            );
        }

        Customer customer = new Customer();

        customer.setOwnerId(lead.getOwnerId());
        customer.setFullName(lead.getFullName());
        customer.setEmail(lead.getEmail());
        customer.setPhone(lead.getPhone());
        customer.setCompany(lead.getCompany());
        customer.setStatus("Active");
        customer.setNotes(lead.getNotes());

        Customer savedCustomer =
            customerRepository.save(customer);

        lead.setStatus("Converted");

        leadRepository.save(lead);

        return savedCustomer;
    }

    // Copy request data into the entity
    private void copyLeadDetails(
            Lead lead, LeadRequest request) {

        lead.setFullName(request.getFullName().trim());
        lead.setEmail(request.getEmail());
        lead.setPhone(request.getPhone());
        lead.setCompany(request.getCompany());
        lead.setSource(request.getSource());
        lead.setStatus(request.getStatus());
        lead.setPriority(request.getPriority());
        lead.setExpectedValue(request.getExpectedValue());
        lead.setNotes(request.getNotes());
    }
}