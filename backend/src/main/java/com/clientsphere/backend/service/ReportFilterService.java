package com.clientsphere.backend.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.clientsphere.backend.entity.Customer;
import com.clientsphere.backend.entity.Lead;
import com.clientsphere.backend.entity.Sale;

@Service
public class ReportFilterService {

    // Validate selected dates

    public void validateDates(
            LocalDate startDate,
            LocalDate endDate) {

        if (startDate != null
                && endDate != null
                && startDate.isAfter(endDate)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Start date cannot be after end date"
            );
        }
    }

    // Check whether a date is within the range

    private boolean isWithinRange(
            LocalDate date,
            LocalDate startDate,
            LocalDate endDate) {

        if (startDate == null && endDate == null) {
            return true;
        }

        if (date == null) {
            return false;
        }

        boolean afterStart =
                startDate == null
                || !date.isBefore(startDate);

        boolean beforeEnd =
                endDate == null
                || !date.isAfter(endDate);

        return afterStart && beforeEnd;
    }

    // Filter customer records

    public List<Customer> filterCustomers(
            List<Customer> customers,
            LocalDate startDate,
            LocalDate endDate) {

        validateDates(startDate, endDate);

        return customers.stream()
                .filter(customer -> isWithinRange(
                        customer.getCreatedAt() == null
                            ? null
                            : customer.getCreatedAt()
                                      .toLocalDate(),
                        startDate,
                        endDate
                ))
                .toList();
    }

    // Filter lead records

    public List<Lead> filterLeads(
            List<Lead> leads,
            LocalDate startDate,
            LocalDate endDate) {

        validateDates(startDate, endDate);

        return leads.stream()
                .filter(lead -> isWithinRange(
                        lead.getCreatedAt() == null
                            ? null
                            : lead.getCreatedAt()
                                  .toLocalDate(),
                        startDate,
                        endDate
                ))
                .toList();
    }

    // Filter sales records

    public List<Sale> filterSales(
            List<Sale> sales,
            LocalDate startDate,
            LocalDate endDate) {

        validateDates(startDate, endDate);

        return sales.stream()
                .filter(sale -> isWithinRange(
                        sale.getSaleDate(),
                        startDate,
                        endDate
                ))
                .toList();
    }

    // Generate reporting period description

    public String getPeriodLabel(
            LocalDate startDate,
            LocalDate endDate) {

        validateDates(startDate, endDate);

        if (startDate == null && endDate == null) {
            return "All Records";
        }

        if (startDate == null) {
            return "Until " + endDate;
        }

        if (endDate == null) {
            return "From " + startDate;
        }

        return startDate + " to " + endDate;
    }
}