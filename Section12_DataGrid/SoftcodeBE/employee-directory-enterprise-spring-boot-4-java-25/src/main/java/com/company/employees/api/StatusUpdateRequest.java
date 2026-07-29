package com.company.employees.api;

import com.company.employees.domain.EmployeeStatus;
import jakarta.validation.constraints.NotNull;

public record StatusUpdateRequest(@NotNull EmployeeStatus status) {
}
