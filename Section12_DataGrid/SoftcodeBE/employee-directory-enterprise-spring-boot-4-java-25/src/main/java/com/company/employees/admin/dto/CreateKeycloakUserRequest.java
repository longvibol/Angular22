package com.company.employees.admin.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateKeycloakUserRequest(
        @NotBlank @Size(min = 3, max = 100) String username,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(max = 100) String firstName,
        @NotBlank @Size(max = 100) String lastName,
        @NotBlank @Size(min = 12, max = 128) String password,
        boolean temporaryPassword,
        @NotBlank @Pattern(regexp = "EMPLOYEE_READER|EMPLOYEE_ADMIN") String role
) {}
