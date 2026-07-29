package com.company.employees.admin;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.company.employees.admin.dto.CreateKeycloakUserRequest;
import com.company.employees.admin.dto.CreatedKeycloakUserResponse;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/admin/users")
public class KeycloakUserAdminController {
    private final KeycloakUserAdminService service;

    public KeycloakUserAdminController(KeycloakUserAdminService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('EMPLOYEE_ADMIN')")
    public CreatedKeycloakUserResponse create(@Valid @RequestBody CreateKeycloakUserRequest request) {
        return service.createUser(request);
    }
}
