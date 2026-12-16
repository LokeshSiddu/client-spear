package com.clientsphere.backend.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public class LeadRequest {

    @NotBlank(message = "Full name is required")
    @Size(max = 100)
    private String fullName;

    @Email(message = "Invalid email address")
    @Size(max = 254)
    private String email;

    @Size(max = 25)
    private String phone;

    @Size(max = 255)
    private String company;

    @Size(max = 255)
    private String source;

    @NotBlank
    @Pattern(
        regexp = "New|Contacted|Qualified|Negotiation|Converted|Lost",
        message = "Invalid lead status"
    )
    private String status = "New";

    @NotBlank
    @Pattern(
        regexp = "Low|Medium|High",
        message = "Invalid priority"
    )
    private String priority = "Medium";

    @DecimalMin(
        value = "0.00",
        message = "Expected value cannot be negative"
    )
    @Digits(integer = 13, fraction = 2)
    private BigDecimal expectedValue;

    @Size(max = 2000)
    private String notes;

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getCompany() {
        return company;
    }

    public void setCompany(String company) {
        this.company = company;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getPriority() {
        return priority;
    }

    public void setPriority(String priority) {
        this.priority = priority;
    }

    public BigDecimal getExpectedValue() {
        return expectedValue;
    }

    public void setExpectedValue(
            BigDecimal expectedValue) {
        this.expectedValue = expectedValue;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}