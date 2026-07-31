package com.company.employees.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import com.company.employees.admin.dto.CreateKeycloakUserRequest;
import com.company.employees.admin.dto.CreatedKeycloakUserResponse;
import com.company.employees.admin.dto.KeycloakUserImportStatus;
import com.company.employees.support.BadRequestException;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

class KeycloakUserExcelImportServiceTest {
    private static final ValidatorFactory VALIDATOR_FACTORY =
            Validation.buildDefaultValidatorFactory();
    private static final Validator VALIDATOR = VALIDATOR_FACTORY.getValidator();

    private StubKeycloakUserAdminService userAdminService;
    private KeycloakUserExcelImportService importService;

    @BeforeEach
    void setUp() {
        userAdminService = new StubKeycloakUserAdminService();
        var properties = new KeycloakAdminProperties(
                "http://localhost:8180",
                "employee-directory",
                "employee-admin-service",
                "secret",
                1000);
        importService = new KeycloakUserExcelImportService(
                userAdminService,
                properties,
                VALIDATOR);
    }

    @AfterAll
    static void closeValidatorFactory() {
        VALIDATOR_FACTORY.close();
    }

    @Test
    void importsValidRowsAndReportsInvalidAndDuplicateRows() throws Exception {
        MockMultipartFile file = workbook(
                new String[] {
                    "username",
                    "email",
                    "firstName",
                    "lastName",
                    "password",
                    "temporaryPassword",
                    "role"
                },
                new String[] {
                    "alice",
                    "alice@example.com",
                    "Alice",
                    "Smith",
                    "ChangeMe123!",
                    "true",
                    "EMPLOYEE_READER"
                },
                new String[] {
                    "ALICE",
                    "alice2@example.com",
                    "Alice",
                    "Jones",
                    "ChangeMe456!",
                    "yes",
                    "EMPLOYEE_READER"
                },
                new String[] {
                    "bob",
                    "not-an-email",
                    "Bob",
                    "Jones",
                    "short",
                    "no",
                    "UNKNOWN_ROLE"
                });

        var response = importService.importUsers(file);

        assertThat(response.totalRows()).isEqualTo(3);
        assertThat(response.created()).isEqualTo(1);
        assertThat(response.skipped()).isEqualTo(1);
        assertThat(response.failed()).isEqualTo(1);
        assertThat(response.results())
                .extracting(result -> result.status())
                .containsExactly(
                        KeycloakUserImportStatus.CREATED,
                        KeycloakUserImportStatus.SKIPPED,
                        KeycloakUserImportStatus.FAILED);
        assertThat(response.results().get(2).message())
                .contains("email", "password", "role");
        assertThat(userAdminService.requests)
                .singleElement()
                .extracting(CreateKeycloakUserRequest::username)
                .isEqualTo("alice");
    }

    @Test
    void rejectsWorkbookWithMissingHeadersBeforeCallingKeycloak() throws Exception {
        MockMultipartFile file = workbook(
                new String[] {"username", "email"},
                new String[] {"alice", "alice@example.com"});

        assertThatThrownBy(() -> importService.importUsers(file))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("missing required headers");

        assertThat(userAdminService.requests).isEmpty();
    }

    private MockMultipartFile workbook(String[] headers, String[]... dataRows)
            throws Exception {
        try (var workbook = new XSSFWorkbook();
                var output = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Users");
            writeRow(sheet.createRow(0), headers);

            for (int index = 0; index < dataRows.length; index++) {
                writeRow(sheet.createRow(index + 1), dataRows[index]);
            }

            workbook.write(output);
            return new MockMultipartFile(
                    "file",
                    "users.xlsx",
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    output.toByteArray());
        }
    }

    private void writeRow(Row row, String[] values) {
        for (int index = 0; index < values.length; index++) {
            row.createCell(index).setCellValue(values[index]);
        }
    }

    private static final class StubKeycloakUserAdminService
            extends KeycloakUserAdminService {
        private final List<CreateKeycloakUserRequest> requests = new ArrayList<>();

        private StubKeycloakUserAdminService() {
            super(null, null, null);
        }

        @Override
        public CreatedKeycloakUserResponse createUser(CreateKeycloakUserRequest request) {
            requests.add(request);
            return new CreatedKeycloakUserResponse(
                    "user-123",
                    request.username(),
                    request.email(),
                    request.role());
        }
    }
}
