package com.company.employees.admin;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.company.employees.admin.dto.CreateKeycloakUserRequest;
import com.company.employees.admin.dto.CreatedKeycloakUserResponse;
import com.company.employees.admin.dto.KeycloakUserImportResponse;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/admin/users")
public class KeycloakUserAdminController {
    private final KeycloakUserAdminService service;
    private final KeycloakUserExcelImportService excelImportService;

    public KeycloakUserAdminController(
            KeycloakUserAdminService service,
            KeycloakUserExcelImportService excelImportService) {
        this.service = service;
        this.excelImportService = excelImportService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('EMPLOYEE_ADMIN')")
    public CreatedKeycloakUserResponse create(@Valid @RequestBody CreateKeycloakUserRequest request) {
        return service.createUser(request);
    }

    @PostMapping(path = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('EMPLOYEE_ADMIN')")
    public KeycloakUserImportResponse importUsers(
            @RequestPart("file") MultipartFile file) {
        return excelImportService.importUsers(file);
    }
}
