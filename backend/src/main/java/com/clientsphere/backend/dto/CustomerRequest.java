
package com.clientsphere.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;

public class CustomerRequest {

    @NotBlank(message = "Customer name is required")
    @Size(max = 100)
    private String fullName;

    @Email(message = "Enter a valid email address")
    @Size(max = 254)
    private String email;

    @Size(max = 25)
    private String phone;

    @Size(max = 255)
    private String company;

    @Size(max = 500)
    private String address;

    @NotBlank(message = "Customer status is required")
    @Pattern(
        regexp = "New|Active|Inactive",
        message = "Invalid customer status"
    )
    private String status = "New";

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

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
