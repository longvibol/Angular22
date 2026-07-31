package com.company.employees.admin;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.apache.poi.EncryptedDocumentException;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.multipart.MultipartFile;

import com.company.employees.admin.dto.CreateKeycloakUserRequest;
import com.company.employees.admin.dto.CreatedKeycloakUserResponse;
import com.company.employees.admin.dto.KeycloakUserImportResponse;
import com.company.employees.admin.dto.KeycloakUserImportRowResult;
import com.company.employees.admin.dto.KeycloakUserImportStatus;
import com.company.employees.support.BadRequestException;
import com.company.employees.support.ConflictException;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;

@Service
public class KeycloakUserExcelImportService {
    private static final Set<String> REQUIRED_HEADERS = Set.of(
            "username",
            "email",
            "firstname",
            "lastname",
            "password",
            "role");

    private final KeycloakUserAdminService userAdminService;
    private final KeycloakAdminProperties properties;
    private final Validator validator;
    private final DataFormatter formatter = new DataFormatter(Locale.ROOT);

    public KeycloakUserExcelImportService(
            KeycloakUserAdminService userAdminService,
            KeycloakAdminProperties properties,
            Validator validator) {
        this.userAdminService = userAdminService;
        this.properties = properties;
        this.validator = validator;
    }

    public KeycloakUserImportResponse importUsers(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("An Excel file is required");
        }

        List<ImportRow> rows = readRows(file);
        if (rows.size() > properties.maxImportRows()) {
            throw new BadRequestException(
                    "Excel file contains %d data rows; the maximum is %d"
                            .formatted(rows.size(), properties.maxImportRows()));
        }

        List<KeycloakUserImportRowResult> results = new ArrayList<>();
        Set<String> usernamesInFile = new HashSet<>();

        for (ImportRow row : rows) {
            results.add(importRow(row, usernamesInFile));
        }

        int created = count(results, KeycloakUserImportStatus.CREATED);
        int skipped = count(results, KeycloakUserImportStatus.SKIPPED);
        int failed = count(results, KeycloakUserImportStatus.FAILED);
        return new KeycloakUserImportResponse(
                rows.size(),
                created,
                skipped,
                failed,
                List.copyOf(results));
    }

    private KeycloakUserImportRowResult importRow(
            ImportRow row,
            Set<String> usernamesInFile) {
        CreateKeycloakUserRequest request;

        try {
            request = toRequest(row);
            validate(request);
        } catch (IllegalArgumentException exception) {
            return failed(row, exception.getMessage());
        }

        String normalizedUsername = request.username().trim().toLowerCase(Locale.ROOT);
        if (!usernamesInFile.add(normalizedUsername)) {
            return new KeycloakUserImportRowResult(
                    row.rowNumber(),
                    request.username(),
                    KeycloakUserImportStatus.SKIPPED,
                    null,
                    "Duplicate username in this Excel file");
        }

        try {
            CreatedKeycloakUserResponse created = userAdminService.createUser(request);
            return new KeycloakUserImportRowResult(
                    row.rowNumber(),
                    request.username(),
                    KeycloakUserImportStatus.CREATED,
                    created.id(),
                    null);
        } catch (ConflictException exception) {
            return new KeycloakUserImportRowResult(
                    row.rowNumber(),
                    request.username(),
                    KeycloakUserImportStatus.SKIPPED,
                    null,
                    exception.getMessage());
        } catch (RestClientResponseException exception) {
            return failed(
                    row,
                    "Keycloak rejected the user (HTTP %d)"
                            .formatted(exception.getStatusCode().value()));
        } catch (RestClientException exception) {
            return failed(row, "Keycloak could not be reached");
        } catch (IllegalStateException exception) {
            return failed(row, exception.getMessage());
        }
    }

    private List<ImportRow> readRows(MultipartFile file) {
        try (InputStream input = file.getInputStream();
                Workbook workbook = WorkbookFactory.create(input)) {
            if (workbook.getNumberOfSheets() == 0) {
                throw new BadRequestException("Excel workbook has no sheets");
            }

            Sheet sheet = workbook.getSheetAt(0);
            Row headerRow = sheet.getRow(sheet.getFirstRowNum());
            Map<String, Integer> headers = readHeaders(headerRow);
            requireHeaders(headers);

            List<ImportRow> rows = new ArrayList<>();
            for (int index = sheet.getFirstRowNum() + 1; index <= sheet.getLastRowNum(); index++) {
                Row row = sheet.getRow(index);
                if (row == null || isBlank(row, headers.values())) {
                    continue;
                }

                Map<String, String> values = new HashMap<>();
                headers.forEach((name, column) -> {
                    String value = cellValue(row, column);
                    values.put(name, "password".equals(name) ? value : value.trim());
                });
                rows.add(new ImportRow(index + 1, Map.copyOf(values)));
            }

            if (rows.isEmpty()) {
                throw new BadRequestException("Excel workbook contains no user rows");
            }
            return rows;
        } catch (BadRequestException exception) {
            throw exception;
        } catch (EncryptedDocumentException exception) {
            throw new BadRequestException("Password-protected Excel files are not supported");
        } catch (IOException | RuntimeException exception) {
            throw new BadRequestException("File is not a readable Excel workbook");
        }
    }

    private Map<String, Integer> readHeaders(Row headerRow) {
        if (headerRow == null) {
            throw new BadRequestException("Excel workbook is missing its header row");
        }

        Map<String, Integer> headers = new LinkedHashMap<>();
        for (Cell cell : headerRow) {
            String header = normalizeHeader(formatter.formatCellValue(cell));
            if (header.isBlank()) {
                continue;
            }
            if (headers.putIfAbsent(header, cell.getColumnIndex()) != null) {
                throw new BadRequestException("Excel workbook contains a duplicate header: " + header);
            }
        }
        return headers;
    }

    private void requireHeaders(Map<String, Integer> headers) {
        List<String> missing = REQUIRED_HEADERS.stream()
                .filter(header -> !headers.containsKey(header))
                .sorted()
                .toList();

        if (!missing.isEmpty()) {
            throw new BadRequestException(
                    "Excel workbook is missing required headers: " + String.join(", ", missing));
        }
    }

    private boolean isBlank(Row row, Iterable<Integer> columns) {
        for (int column : columns) {
            if (!cellValue(row, column).isBlank()) {
                return false;
            }
        }
        return true;
    }

    private String cellValue(Row row, int column) {
        Cell cell = row.getCell(column, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);
        return cell == null ? "" : formatter.formatCellValue(cell);
    }

    private CreateKeycloakUserRequest toRequest(ImportRow row) {
        Map<String, String> values = row.values();
        return new CreateKeycloakUserRequest(
                values.getOrDefault("username", ""),
                values.getOrDefault("email", ""),
                values.getOrDefault("firstname", ""),
                values.getOrDefault("lastname", ""),
                values.getOrDefault("password", ""),
                parseBoolean(values.get("temporarypassword"), true),
                values.getOrDefault("role", "").toUpperCase(Locale.ROOT));
    }

    private boolean parseBoolean(String value, boolean defaultValue) {
        if (value == null || value.isBlank()) {
            return defaultValue;
        }

        return switch (value.trim().toLowerCase(Locale.ROOT)) {
            case "true", "yes", "y", "1" -> true;
            case "false", "no", "n", "0" -> false;
            default -> throw new IllegalArgumentException(
                    "temporaryPassword must be true/false, yes/no, or 1/0");
        };
    }

    private void validate(CreateKeycloakUserRequest request) {
        Set<ConstraintViolation<CreateKeycloakUserRequest>> violations =
                validator.validate(request);
        if (violations.isEmpty()) {
            return;
        }

        String message = violations.stream()
                .sorted(Comparator.comparing(v -> v.getPropertyPath().toString()))
                .map(this::formatViolation)
                .collect(Collectors.joining("; "));
        throw new IllegalArgumentException(message);
    }

    private String formatViolation(ConstraintViolation<CreateKeycloakUserRequest> violation) {
        return violation.getPropertyPath() + " " + violation.getMessage();
    }

    private KeycloakUserImportRowResult failed(ImportRow row, String message) {
        return new KeycloakUserImportRowResult(
                row.rowNumber(),
                row.values().getOrDefault("username", ""),
                KeycloakUserImportStatus.FAILED,
                null,
                message);
    }

    private int count(
            List<KeycloakUserImportRowResult> results,
            KeycloakUserImportStatus status) {
        return (int) results.stream()
                .filter(result -> result.status() == status)
                .count();
    }

    private String normalizeHeader(String header) {
        return header == null
                ? ""
                : header.trim()
                        .toLowerCase(Locale.ROOT)
                        .replace("_", "")
                        .replace("-", "")
                        .replace(" ", "");
    }

    private record ImportRow(int rowNumber, Map<String, String> values) {}
}
