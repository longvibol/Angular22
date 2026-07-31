package com.company.employees.admin.dto;

public record KeycloakUserImportRowResult(
        int rowNumber,
        String username,
        KeycloakUserImportStatus status,
        String userId,
        String message) {}
