package com.company.employees.admin.dto;

import java.util.List;

public record KeycloakUserImportResponse(
        int totalRows,
        int created,
        int skipped,
        int failed,
        List<KeycloakUserImportRowResult> results) {}
