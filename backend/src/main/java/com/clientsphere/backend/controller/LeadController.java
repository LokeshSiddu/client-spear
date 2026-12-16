package com.clientsphere.backend.controller;

import com.clientsphere.backend.entity.Lead;
import com.clientsphere.backend.entity.Customer;
import com.clientsphere.backend.dto.LeadRequest;
import com.clientsphere.backend.service.LeadService;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/leads")
public class LeadController {

    private final LeadService leadService;

    public LeadController(LeadService leadService) {
        this.leadService = leadService;
    }

    // Add new lead
    @PostMapping
    public ResponseEntity<Lead> addLead(
            @Valid @RequestBody LeadRequest request) {

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(leadService.addLead(request));
    }

    // Get all leads
    @GetMapping
    public List<Lead> getAllLeads() {

        return leadService.getAllLeads();
    }

    // Get lead by ID
    @GetMapping("/{id}")
    public Lead getLeadById(
            @PathVariable Long id) {

        return leadService.getLeadById(id);
    }

    // Update lead
    @PutMapping("/{id}")
    public Lead updateLead(
            @PathVariable Long id,
            @Valid @RequestBody LeadRequest request) {

        return leadService.updateLead(id, request);
    }

    // Delete lead
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteLead(
            @PathVariable Long id) {

        leadService.deleteLead(id);

        return ResponseEntity.noContent().build();
    }

    // Search leads
    @GetMapping("/search")
    public List<Lead> searchLeads(
            @RequestParam(defaultValue = "")
            String keyword) {

        return leadService.searchLeads(keyword);
    }

    // Filter leads by status
    @GetMapping("/status")
    public List<Lead> getLeadsByStatus(
            @RequestParam String status) {

        return leadService.getLeadsByStatus(status);
    }

    // Filter leads by priority
    @GetMapping("/priority")
    public List<Lead> getLeadsByPriority(
            @RequestParam String priority) {

        return leadService.getLeadsByPriority(priority);
    }

    // Get lead statistics
    @GetMapping("/stats")
    public Map<String, Object> getLeadStats() {

        return leadService.getLeadStats();
    }

    // Convert lead into customer
    @PostMapping("/{id}/convert")
    public ResponseEntity<Customer> convertLead(
            @PathVariable Long id) {

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(leadService.convertLead(id));
    }
}