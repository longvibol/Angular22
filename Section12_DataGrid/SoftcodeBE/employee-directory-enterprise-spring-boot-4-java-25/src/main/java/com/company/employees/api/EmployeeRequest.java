package com.company.employees.api;

import com.company.employees.domain.EmployeeStatus;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public record EmployeeRequest(
    @NotBlank @Size(max=80) String firstName,
    @NotBlank @Size(max=80) String lastName,
    @NotBlank @Email @Size(max=254) String email,
    @Size(max=40) String phone,
    @NotBlank @Size(max=100) String department,
    @NotBlank @Size(max=120) String designation,
    @NotNull @DecimalMin("0.00") @Digits(integer=13, fraction=2) BigDecimal salary,
    @NotNull @PastOrPresent LocalDate joinDate,
    @NotNull EmployeeStatus status,
    @NotBlank @Size(max=100) String location,
    @Positive Long managerId,
    @Size(max=500) String avatar
) {}
