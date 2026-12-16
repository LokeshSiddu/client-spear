package com.clientsphere.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class GoogleLinkRequest {

    @NotBlank(message = "Password is required")
    @Size(max = 72)
    private String password;

    public GoogleLinkRequest() {
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}